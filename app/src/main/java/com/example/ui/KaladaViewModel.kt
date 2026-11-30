package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.api.ApiRepository
import com.example.data.local.StudioPreferences
import com.example.data.local.StudioSettingsSnapshot
import com.example.data.model.BuildRun
import com.example.data.model.BuildStatus
import com.example.data.model.BuildType
import com.example.data.model.CreateProjectRequest
import com.example.data.model.CreditsOverview
import com.example.data.model.FrameworkType
import com.example.data.model.GenerationStage
import com.example.data.model.GitHubConnection
import com.example.data.model.OtpFlowMode
import com.example.data.model.ProjectDetail
import com.example.data.model.ProjectSummary
import com.example.data.model.StarterTemplate
import com.example.data.model.UserPlan
import com.example.util.AndroidHelpers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val isRegisterMode: Boolean = false,
    val isOtpLoginMode: Boolean = false,
    val activeOtpFlow: OtpFlowMode? = null,
    val email: String = "",
    val password: String = "",
    val displayName: String = "",
    val otpCode: String = "",
    val newPasswordForReset: String = "",
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

data class AccountSecurityUiState(
    val isSyncingConfig: Boolean = false,
    val pendingNewEmail: String = "",
    val emailChangeOtpSent: Boolean = false,
    val emailChangeOtpCode: String = "",
    val isProcessing: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

data class ProjectsUiState(
    val isLoading: Boolean = false,
    val projects: List<ProjectSummary> = emptyList(),
    val selectedFrameworkFilter: FrameworkType? = null,
    val searchQuery: String = "",
    val errorMessage: String? = null
)

data class NewProjectUiState(
    val appName: String = "",
    val description: String = "",
    val framework: FrameworkType = FrameworkType.KOTLIN,
    val starterTemplate: StarterTemplate = StarterTemplate.NONE,
    val isPrivateRepo: Boolean = true,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

data class ProjectDetailUiState(
    val isLoading: Boolean = false,
    val project: ProjectDetail? = null,
    val isDeveloperMode: Boolean = false,
    val isSendingEdit: Boolean = false,
    val isTriggeringBuild: Boolean = false,
    val isExportingZip: Boolean = false,
    val selectedFilePath: String? = null,
    val errorMessage: String? = null
)

data class CreditsUiState(
    val isLoading: Boolean = false,
    val overview: CreditsOverview? = null,
    val errorMessage: String? = null
)

sealed interface UiEvent {
    data class ShowMessage(val text: String) : UiEvent
    data class OpenCustomTab(val url: String) : UiEvent
    data class NavigateToProgress(val projectId: String) : UiEvent
    data class NavigateToProject(val projectId: String) : UiEvent
}

class KaladaViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = StudioPreferences(application.applicationContext)
    private val repository = ApiRepository(preferences)

    val settings: StateFlow<StudioSettingsSnapshot> = repository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = StudioSettingsSnapshot()
        )

    private val _githubConnection = MutableStateFlow(GitHubConnection(connected = false))
    val githubConnection: StateFlow<GitHubConnection> = _githubConnection.asStateFlow()

    private val _authState = MutableStateFlow(AuthUiState())
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _projectsState = MutableStateFlow(ProjectsUiState())
    val projectsState: StateFlow<ProjectsUiState> = _projectsState.asStateFlow()

    private val _newProjectState = MutableStateFlow(NewProjectUiState())
    val newProjectState: StateFlow<NewProjectUiState> = _newProjectState.asStateFlow()

    private val _projectDetailState = MutableStateFlow(ProjectDetailUiState())
    val projectDetailState: StateFlow<ProjectDetailUiState> = _projectDetailState.asStateFlow()

    private val _creditsState = MutableStateFlow(CreditsUiState())
    val creditsState: StateFlow<CreditsUiState> = _creditsState.asStateFlow()

    private val _accountSecurityState = MutableStateFlow(AccountSecurityUiState())
    val accountSecurityState: StateFlow<AccountSecurityUiState> = _accountSecurityState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>()
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private var generationPollJob: Job? = null
    private var buildPollJob: Job? = null

    init {
        var didInitialRefresh = false
        viewModelScope.launch {
            settings.collect { snap ->
                repository.updateCachedSnapshot(snap)
                if (snap.githubUsername.isNotBlank()) {
                    _githubConnection.value = GitHubConnection(
                        connected = true,
                        username = snap.githubUsername
                    )
                }
                if (!didInitialRefresh && snap.isLoggedIn) {
                    didInitialRefresh = true
                    refreshSessionData()
                }
            }
        }
        fetchSupabaseConfig(showToast = false)
    }

    fun fetchSupabaseConfig(showToast: Boolean = true) {
        viewModelScope.launch {
            _accountSecurityState.update { it.copy(isSyncingConfig = true) }
            repository.fetchProjectConfig()
                .onSuccess { cfg ->
                    _accountSecurityState.update { it.copy(isSyncingConfig = false) }
                    if (showToast) {
                        val hasKey = !cfg.anonKey.isNullOrBlank() || !cfg.publicKey.isNullOrBlank() || !cfg.publishableKey.isNullOrBlank()
                        val msg = if (hasKey) {
                            "Synced Supabase URL & keys from smooth-api."
                        } else {
                            "Connected to smooth-api config endpoint."
                        }
                        _events.emit(UiEvent.ShowMessage(msg))
                    }
                }
                .onFailure { err ->
                    _accountSecurityState.update { it.copy(isSyncingConfig = false) }
                    if (showToast) {
                        _events.emit(
                            UiEvent.ShowMessage(
                                err.message ?: "Could not fetch /config from smooth-api"
                            )
                        )
                    }
                }
        }
    }

    fun refreshSessionData() {
        viewModelScope.launch {
            repository.getGitHubStatus().onSuccess { conn ->
                _githubConnection.value = conn
            }
            loadProjects()
            loadCredits()
        }
    }

    // ---- Auth, OTP Flows & GitHub Connect ----

    fun updateAuthFields(
        email: String? = null,
        password: String? = null,
        displayName: String? = null,
        isRegisterMode: Boolean? = null,
        otpCode: String? = null,
        newPasswordForReset: String? = null
    ) {
        _authState.update { current ->
            val switchingTab = isRegisterMode != null && isRegisterMode != current.isRegisterMode
            current.copy(
                email = email ?: current.email,
                password = password ?: current.password,
                displayName = displayName ?: current.displayName,
                isRegisterMode = isRegisterMode ?: current.isRegisterMode,
                isOtpLoginMode = if (switchingTab) false else current.isOtpLoginMode,
                activeOtpFlow = if (switchingTab) null else current.activeOtpFlow,
                otpCode = if (switchingTab) "" else (otpCode ?: current.otpCode),
                newPasswordForReset = if (switchingTab) "" else (newPasswordForReset ?: current.newPasswordForReset),
                statusMessage = if (switchingTab) null else current.statusMessage,
                errorMessage = null
            )
        }
    }

    fun toggleOtpLoginMode() {
        _authState.update { current ->
            current.copy(
                isOtpLoginMode = !current.isOtpLoginMode,
                isRegisterMode = false,
                activeOtpFlow = null,
                otpCode = "",
                statusMessage = null,
                errorMessage = null
            )
        }
    }

    fun startPasswordResetFlow() {
        val email = _authState.value.email.trim()
        if (!email.contains("@") || !email.contains(".")) {
            _authState.update { it.copy(errorMessage = "Enter a valid account email address first.") }
            return
        }
        viewModelScope.launch {
            _authState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            repository.requestPasswordResetOtp(email)
                .onSuccess { msg ->
                    _authState.update {
                        it.copy(
                            isLoading = false,
                            isRegisterMode = false,
                            activeOtpFlow = OtpFlowMode.PASSWORD_RESET,
                            otpCode = "",
                            newPasswordForReset = "",
                            statusMessage = msg
                        )
                    }
                }
                .onFailure { err ->
                    _authState.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Could not send password reset OTP")
                    }
                }
        }
    }

    fun cancelOtpFlow() {
        _authState.update {
            it.copy(
                activeOtpFlow = null,
                otpCode = "",
                newPasswordForReset = "",
                statusMessage = null,
                errorMessage = null
            )
        }
    }

    fun submitAuth(onSuccess: () -> Unit) {
        val state = _authState.value
        if (state.activeOtpFlow != null) {
            submitOtpVerification(onSuccess)
            return
        }
        val cleanEmail = state.email.trim()
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            _authState.update { it.copy(errorMessage = "Enter a valid email address.") }
            return
        }
        if (state.isRegisterMode && state.password.length < 6) {
            _authState.update { it.copy(errorMessage = "Password must be at least 6 characters.") }
            return
        }
        if (!state.isRegisterMode && !state.isOtpLoginMode && state.password.isBlank()) {
            _authState.update { it.copy(errorMessage = "Enter your password or switch to Email OTP.") }
            return
        }
        viewModelScope.launch {
            _authState.update { it.copy(isLoading = true, errorMessage = null, statusMessage = null) }
            when {
                state.isRegisterMode -> {
                    repository.register(state.email, state.password, state.displayName)
                        .onSuccess { auth ->
                            if (auth.requiresOtpVerification || auth.token.isBlank()) {
                                _authState.update {
                                    it.copy(
                                        isLoading = false,
                                        activeOtpFlow = OtpFlowMode.SIGNUP,
                                        otpCode = "",
                                        statusMessage = auth.statusMessage
                                            ?: "Enter the 6-digit OTP sent to ${state.email.trim()}."
                                    )
                                }
                            } else {
                                _githubConnection.value = auth.github
                                _authState.update { it.copy(isLoading = false) }
                                refreshSessionData()
                                onSuccess()
                            }
                        }
                        .onFailure { err ->
                            _authState.update {
                                it.copy(isLoading = false, errorMessage = err.message ?: "Sign up failed")
                            }
                        }
                }

                state.isOtpLoginMode -> {
                    repository.requestEmailOtpSignIn(state.email)
                        .onSuccess { msg ->
                            _authState.update {
                                it.copy(
                                    isLoading = false,
                                    activeOtpFlow = OtpFlowMode.EMAIL_SIGN_IN,
                                    otpCode = "",
                                    statusMessage = msg
                                )
                            }
                        }
                        .onFailure { err ->
                            _authState.update {
                                it.copy(isLoading = false, errorMessage = err.message ?: "Could not send OTP")
                            }
                        }
                }

                else -> {
                    repository.login(state.email, state.password)
                        .onSuccess { auth ->
                            if (auth.requiresOtpVerification || auth.token.isBlank()) {
                                _authState.update {
                                    it.copy(
                                        isLoading = false,
                                        activeOtpFlow = OtpFlowMode.EMAIL_SIGN_IN,
                                        otpCode = "",
                                        statusMessage = auth.statusMessage
                                            ?: "Enter the 6-digit OTP sent to ${state.email.trim()}."
                                    )
                                }
                            } else {
                                _githubConnection.value = auth.github
                                _authState.update { it.copy(isLoading = false) }
                                refreshSessionData()
                                onSuccess()
                            }
                        }
                        .onFailure { err ->
                            val msg = err.message ?: "Sign in failed"
                            if (msg.contains("not confirmed", ignoreCase = true)) {
                                repository.resendOtp(OtpFlowMode.SIGNUP, state.email)
                                    .onSuccess { resendMsg ->
                                        _authState.update {
                                            it.copy(
                                                isLoading = false,
                                                activeOtpFlow = OtpFlowMode.SIGNUP,
                                                otpCode = "",
                                                statusMessage = "Account email not confirmed yet. $resendMsg"
                                            )
                                        }
                                    }
                                    .onFailure {
                                        _authState.update {
                                            it.copy(isLoading = false, errorMessage = msg)
                                        }
                                    }
                            } else {
                                _authState.update {
                                    it.copy(isLoading = false, errorMessage = msg)
                                }
                            }
                        }
                }
            }
        }
    }

    fun submitOtpVerification(onSuccess: () -> Unit) {
        val state = _authState.value
        val mode = state.activeOtpFlow ?: return
        val code = state.otpCode.trim()
        if (code.length < 4) {
            _authState.update { it.copy(errorMessage = "Enter the 6-digit OTP code from your email.") }
            return
        }
        if (mode == OtpFlowMode.PASSWORD_RESET && state.newPasswordForReset.length < 6) {
            _authState.update { it.copy(errorMessage = "Enter a new password of at least 6 characters.") }
            return
        }
        viewModelScope.launch {
            _authState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.verifyOtp(
                mode = mode,
                email = state.email,
                otpCode = code,
                newPassword = if (mode == OtpFlowMode.PASSWORD_RESET) state.newPasswordForReset else null
            ).onSuccess { auth ->
                if (auth.token.isNotBlank()) {
                    _githubConnection.value = auth.github
                    _authState.update {
                        it.copy(
                            isLoading = false,
                            activeOtpFlow = null,
                            otpCode = "",
                            newPasswordForReset = "",
                            statusMessage = null
                        )
                    }
                    refreshSessionData()
                    if (mode == OtpFlowMode.PASSWORD_RESET) {
                        _events.emit(UiEvent.ShowMessage("Password updated and signed in."))
                    }
                    onSuccess()
                } else {
                    _authState.update {
                        it.copy(
                            isLoading = false,
                            activeOtpFlow = null,
                            otpCode = "",
                            newPasswordForReset = "",
                            statusMessage = "Verified! Please sign in with your password."
                        )
                    }
                }
            }.onFailure { err ->
                _authState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "Invalid or expired OTP code")
                }
            }
        }
    }

    fun resendActiveOtp() {
        val state = _authState.value
        val mode = state.activeOtpFlow ?: return
        viewModelScope.launch {
            _authState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = when (mode) {
                OtpFlowMode.EMAIL_SIGN_IN -> repository.requestEmailOtpSignIn(state.email)
                OtpFlowMode.PASSWORD_RESET -> repository.requestPasswordResetOtp(state.email)
                else -> repository.resendOtp(mode, state.email)
            }
            result.onSuccess { msg ->
                _authState.update { it.copy(isLoading = false, statusMessage = msg) }
            }.onFailure { err ->
                _authState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "Failed to resend OTP")
                }
            }
        }
    }

    fun switchSignupToEmailOtpSignIn() {
        val cleanEmail = _authState.value.email.trim()
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            _authState.update { it.copy(errorMessage = "Enter a valid email address first.") }
            return
        }
        viewModelScope.launch {
            _authState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.requestEmailOtpSignIn(cleanEmail)
                .onSuccess { msg ->
                    _authState.update {
                        it.copy(
                            isLoading = false,
                            isRegisterMode = false,
                            isOtpLoginMode = true,
                            activeOtpFlow = OtpFlowMode.EMAIL_SIGN_IN,
                            otpCode = "",
                            statusMessage = msg
                        )
                    }
                }
                .onFailure { err ->
                    _authState.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Could not send Sign-In OTP")
                    }
                }
        }
    }

    fun updateAccountSecurityFields(pendingNewEmail: String? = null, emailChangeOtpCode: String? = null) {
        _accountSecurityState.update { current ->
            current.copy(
                pendingNewEmail = pendingNewEmail ?: current.pendingNewEmail,
                emailChangeOtpCode = emailChangeOtpCode ?: current.emailChangeOtpCode,
                errorMessage = null
            )
        }
    }

    fun resetEmailChangeDialog() {
        _accountSecurityState.update {
            it.copy(
                pendingNewEmail = "",
                emailChangeOtpSent = false,
                emailChangeOtpCode = "",
                isProcessing = false,
                statusMessage = null,
                errorMessage = null
            )
        }
    }

    fun requestEmailChangeOtp() {
        val newEmail = _accountSecurityState.value.pendingNewEmail.trim()
        if (!newEmail.contains("@")) {
            _accountSecurityState.update { it.copy(errorMessage = "Enter a valid new email address.") }
            return
        }
        viewModelScope.launch {
            _accountSecurityState.update { it.copy(isProcessing = true, errorMessage = null, statusMessage = null) }
            repository.requestEmailChangeOtp(newEmail)
                .onSuccess { msg ->
                    _accountSecurityState.update {
                        it.copy(
                            isProcessing = false,
                            emailChangeOtpSent = true,
                            emailChangeOtpCode = "",
                            statusMessage = msg
                        )
                    }
                }
                .onFailure { err ->
                    _accountSecurityState.update {
                        it.copy(isProcessing = false, errorMessage = err.message ?: "Failed to send email change OTP")
                    }
                }
        }
    }

    fun confirmEmailChangeOtp(onCompleted: () -> Unit) {
        val state = _accountSecurityState.value
        val newEmail = state.pendingNewEmail.trim()
        val otpCode = state.emailChangeOtpCode.trim()
        if (otpCode.length < 4) {
            _accountSecurityState.update { it.copy(errorMessage = "Enter the 6-digit OTP sent to $newEmail.") }
            return
        }
        viewModelScope.launch {
            _accountSecurityState.update { it.copy(isProcessing = true, errorMessage = null) }
            repository.confirmEmailChangeOtp(newEmail, otpCode)
                .onSuccess { confirmedEmail ->
                    _authState.update { it.copy(email = confirmedEmail) }
                    resetEmailChangeDialog()
                    _events.emit(UiEvent.ShowMessage("Email address changed to $confirmedEmail"))
                    onCompleted()
                }
                .onFailure { err ->
                    _accountSecurityState.update {
                        it.copy(isProcessing = false, errorMessage = err.message ?: "OTP verification failed")
                    }
                }
        }
    }

    fun updateAccountPassword(newPassword: String, onCompleted: () -> Unit) {
        if (newPassword.length < 6) {
            _accountSecurityState.update { it.copy(errorMessage = "Password must be at least 6 characters.") }
            return
        }
        viewModelScope.launch {
            _accountSecurityState.update { it.copy(isProcessing = true, errorMessage = null) }
            repository.updatePassword(newPassword)
                .onSuccess { msg ->
                    _accountSecurityState.update { it.copy(isProcessing = false, errorMessage = null) }
                    _events.emit(UiEvent.ShowMessage(msg))
                    onCompleted()
                }
                .onFailure { err ->
                    _accountSecurityState.update {
                        it.copy(isProcessing = false, errorMessage = err.message ?: "Failed to update password")
                    }
                }
        }
    }

    fun launchGitHubConnect() {
        viewModelScope.launch {
            repository.getGitHubAuthUrl()
                .onSuccess { url ->
                    _events.emit(UiEvent.OpenCustomTab(url))
                }
                .onFailure { err ->
                    _events.emit(UiEvent.ShowMessage(err.message ?: "Failed to fetch GitHub OAuth URL"))
                }
        }
    }

    fun handleGitHubDeepLink(uri: Uri) {
        if (uri.scheme == "kaladaappdeveloper") {
            val fragmentParams = parseUrlEncodedParams(uri.fragment)
            val errorMsg = uri.getQueryParameter("error_description")
                ?: fragmentParams["error_description"]
                ?: uri.getQueryParameter("error")
                ?: fragmentParams["error"]
            if (!errorMsg.isNullOrBlank()) {
                viewModelScope.launch {
                    _events.emit(UiEvent.ShowMessage("GitHub auth error: $errorMsg"))
                }
                return
            }

            val code = uri.getQueryParameter("code") ?: fragmentParams["code"]
            val username = uri.getQueryParameter("username") ?: fragmentParams["username"]
            val accessToken = uri.getQueryParameter("access_token") ?: fragmentParams["access_token"]
            val refreshToken = uri.getQueryParameter("refresh_token") ?: fragmentParams["refresh_token"]
            val providerToken = uri.getQueryParameter("provider_token") ?: fragmentParams["provider_token"]

            viewModelScope.launch {
                repository.completeGitHubCallback(
                    code = code,
                    username = username,
                    accessToken = accessToken,
                    refreshToken = refreshToken,
                    providerToken = providerToken
                ).onSuccess { conn ->
                    _githubConnection.value = conn
                    if (!accessToken.isNullOrBlank()) {
                        refreshSessionData()
                    }
                    _events.emit(UiEvent.ShowMessage("GitHub connected as @${conn.username ?: "builder"}"))
                }.onFailure { err ->
                    _events.emit(UiEvent.ShowMessage(err.message ?: "GitHub connection failed"))
                }
            }
        }
    }

    private fun parseUrlEncodedParams(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split("&").mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx <= 0) return@mapNotNull null
            val key = java.net.URLDecoder.decode(pair.substring(0, idx), "UTF-8")
            val value = java.net.URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
            key to value
        }.toMap()
    }

    fun disconnectGitHub() {
        viewModelScope.launch {
            repository.disconnectGitHub().onSuccess { conn ->
                _githubConnection.value = conn
                _events.emit(UiEvent.ShowMessage("GitHub disconnected"))
            }
        }
    }

    fun signOut(onSignedOut: () -> Unit) {
        viewModelScope.launch {
            stopPolling()
            repository.signOut()
            _githubConnection.value = GitHubConnection(connected = false)
            onSignedOut()
        }
    }

    // ---- Projects List ----

    fun loadProjects() {
        viewModelScope.launch {
            _projectsState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.getProjects()
                .onSuccess { list ->
                    _projectsState.update { it.copy(isLoading = false, projects = list) }
                }
                .onFailure { err ->
                    _projectsState.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Unable to load projects")
                    }
                }
        }
    }

    fun setProjectsFilter(framework: FrameworkType? = _projectsState.value.selectedFrameworkFilter, query: String? = null) {
        _projectsState.update { current ->
            current.copy(
                selectedFrameworkFilter = framework,
                searchQuery = query ?: current.searchQuery
            )
        }
    }

    // ---- New Project ----

    fun updateNewProject(
        appName: String? = null,
        description: String? = null,
        framework: FrameworkType? = null,
        starterTemplate: StarterTemplate? = null,
        isPrivateRepo: Boolean? = null
    ) {
        _newProjectState.update { current ->
            val nextTemplate = starterTemplate ?: current.starterTemplate
            val nextDescription = when {
                description != null -> description
                starterTemplate != null && starterTemplate != StarterTemplate.NONE &&
                    (current.description.isBlank() || current.description == current.starterTemplate.defaultPrompt) ->
                    starterTemplate.defaultPrompt
                else -> current.description
            }
            val nextName = when {
                appName != null -> appName
                starterTemplate != null && starterTemplate != StarterTemplate.NONE && current.appName.isBlank() ->
                    "My ${starterTemplate.title}"
                else -> current.appName
            }
            current.copy(
                appName = nextName,
                description = nextDescription,
                framework = framework ?: current.framework,
                starterTemplate = nextTemplate,
                isPrivateRepo = isPrivateRepo ?: current.isPrivateRepo,
                errorMessage = null
            )
        }
    }

    fun generateProject() {
        val state = _newProjectState.value
        val name = state.appName.trim().ifBlank { "Untitled App" }
        val desc = state.description.trim()
        if (desc.length < 10) {
            _newProjectState.update {
                it.copy(errorMessage = "Describe your app in at least 10 characters so the builder knows what to generate.")
            }
            return
        }
        viewModelScope.launch {
            _newProjectState.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.createProject(
                CreateProjectRequest(
                    name = name,
                    description = desc,
                    framework = state.framework,
                    starterTemplate = state.starterTemplate,
                    isPrivateRepo = state.isPrivateRepo
                )
            ).onSuccess { detail ->
                _projectDetailState.update {
                    it.copy(
                        project = detail,
                        isDeveloperMode = settings.value.defaultDeveloperMode,
                        selectedFilePath = detail.files.firstOrNull()?.path
                    )
                }
                _newProjectState.value = NewProjectUiState()
                loadProjects()
                loadCredits()
                _events.emit(UiEvent.NavigateToProgress(detail.id))
            }.onFailure { err ->
                _newProjectState.update {
                    it.copy(isSubmitting = false, errorMessage = err.message ?: "Failed to start generation")
                }
            }
        }
    }

    // ---- Generation Progress & Project Workspace ----

    fun startPollingGeneration(projectId: String) {
        generationPollJob?.cancel()
        generationPollJob = viewModelScope.launch {
            while (isActive) {
                repository.getProject(projectId).onSuccess { detail ->
                    _projectDetailState.update { state ->
                        state.copy(
                            isLoading = false,
                            project = detail,
                            selectedFilePath = state.selectedFilePath
                                ?: detail.files.firstOrNull()?.path
                        )
                    }
                    if (detail.stage == GenerationStage.DONE || detail.stage == GenerationStage.FAILED) {
                        loadProjects()
                        loadCredits()
                        generationPollJob?.cancel()
                    }
                }
                delay(2000)
            }
        }
    }

    fun loadProjectDetail(projectId: String) {
        viewModelScope.launch {
            _projectDetailState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    isDeveloperMode = settings.value.defaultDeveloperMode
                )
            }
            repository.getProject(projectId)
                .onSuccess { detail ->
                    _projectDetailState.update {
                        it.copy(
                            isLoading = false,
                            project = detail,
                            selectedFilePath = detail.files.firstOrNull()?.path
                        )
                    }
                    if (detail.builds.any { isBuildActive(it.status) }) {
                        startPollingBuilds(projectId)
                    }
                }
                .onFailure { err ->
                    _projectDetailState.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Failed to load project")
                    }
                }
        }
    }

    fun startPollingBuilds(projectId: String) {
        buildPollJob?.cancel()
        buildPollJob = viewModelScope.launch {
            while (isActive) {
                repository.getProjectBuilds(projectId).onSuccess { builds ->
                    _projectDetailState.update { state ->
                        val current = state.project ?: return@update state
                        state.copy(project = current.copy(builds = builds))
                    }
                    if (builds.none { isBuildActive(it.status) }) {
                        loadProjects()
                        loadCredits()
                        buildPollJob?.cancel()
                    }
                }
                delay(3000)
            }
        }
    }

    fun stopPolling() {
        generationPollJob?.cancel()
        buildPollJob?.cancel()
    }

    fun toggleDeveloperMode(developerMode: Boolean) {
        _projectDetailState.update { it.copy(isDeveloperMode = developerMode) }
    }

    fun selectCodeFile(path: String) {
        _projectDetailState.update { it.copy(selectedFilePath = path) }
    }

    fun sendChatEdit(projectId: String, instruction: String) {
        val trimmed = instruction.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            _projectDetailState.update { it.copy(isSendingEdit = true, errorMessage = null) }
            repository.editProjectByChat(projectId, trimmed)
                .onSuccess { updated ->
                    _projectDetailState.update {
                        it.copy(
                            isSendingEdit = false,
                            project = updated,
                            selectedFilePath = updated.chatHistory.lastOrNull()?.affectedFiles?.firstOrNull()
                                ?: it.selectedFilePath
                        )
                    }
                    loadCredits()
                    startPollingBuilds(projectId)
                    _events.emit(UiEvent.ShowMessage("Updated files & committed ${updated.latestCommitSha}"))
                }
                .onFailure { err ->
                    _projectDetailState.update { it.copy(isSendingEdit = false) }
                    _events.emit(UiEvent.ShowMessage(err.message ?: "Failed to apply edit"))
                }
        }
    }

    fun triggerBuild(projectId: String, buildType: BuildType) {
        viewModelScope.launch {
            _projectDetailState.update { it.copy(isTriggeringBuild = true) }
            repository.triggerBuild(projectId, buildType)
                .onSuccess { run ->
                    _projectDetailState.update { state ->
                        val current = state.project ?: return@update state.copy(isTriggeringBuild = false)
                        state.copy(
                            isTriggeringBuild = false,
                            project = current.copy(
                                builds = listOf(run) + current.builds,
                                releaseConfirmed = current.releaseConfirmed || buildType == BuildType.RELEASE_APK
                            )
                        )
                    }
                    loadCredits()
                    startPollingBuilds(projectId)
                    _events.emit(UiEvent.ShowMessage("${buildType.label} started (#${run.runId})"))
                }
                .onFailure { err ->
                    _projectDetailState.update { it.copy(isTriggeringBuild = false) }
                    _events.emit(UiEvent.ShowMessage(err.message ?: "Could not start build"))
                }
        }
    }

    fun exportProjectZip(context: Context, projectId: String) {
        viewModelScope.launch {
            _projectDetailState.update { it.copy(isExportingZip = true) }
            repository.exportProjectZip(projectId)
                .onSuccess { result ->
                    _projectDetailState.update { it.copy(isExportingZip = false) }
                    val remoteUrl = result.downloadUrl
                    if (!remoteUrl.isNullOrBlank()) {
                        AndroidHelpers.downloadFileWithDownloadManager(
                            context = context,
                            url = remoteUrl,
                            fileName = result.fileName,
                            mimeType = "application/zip",
                            description = "Exporting project archive from Kalada App Developer"
                        ).onSuccess {
                            _events.emit(UiEvent.ShowMessage("Downloading ${result.fileName} to Downloads"))
                        }.onFailure { err ->
                            _events.emit(UiEvent.ShowMessage(err.message ?: "ZIP download failed"))
                        }
                    } else {
                        AndroidHelpers.exportFilesAsZipAndShare(
                            context = context,
                            zipFileName = result.fileName,
                            files = result.files
                        ).onSuccess {
                            _events.emit(UiEvent.ShowMessage("Exported ${result.fileName} (${result.files.size} files)"))
                        }.onFailure { err ->
                            _events.emit(UiEvent.ShowMessage(err.message ?: "ZIP export failed"))
                        }
                    }
                }
                .onFailure { err ->
                    _projectDetailState.update { it.copy(isExportingZip = false) }
                    _events.emit(UiEvent.ShowMessage(err.message ?: "Failed to export ZIP"))
                }
        }
    }

    fun downloadApk(context: Context, build: BuildRun, appName: String) {
        val url = build.apkUrl
        if (url.isNullOrBlank()) {
            viewModelScope.launch {
                _events.emit(UiEvent.ShowMessage("APK artifact is not ready yet."))
            }
            return
        }
        val cleanName = appName.lowercase().replace(Regex("[^a-z0-9]+"), "-")
        val fileName = "$cleanName-${build.buildType.apiValue}-${build.commitSha}.apk"
        AndroidHelpers.downloadFileWithDownloadManager(
            context = context,
            url = url,
            fileName = fileName,
            mimeType = "application/vnd.android.package-archive",
            description = "Kalada App Developer · ${build.buildType.label}"
        ).onSuccess {
            viewModelScope.launch {
                _events.emit(UiEvent.ShowMessage("APK queued in Android DownloadManager ($fileName)"))
            }
        }.onFailure {
            // Fallback: open direct download URL in Custom Tab if DownloadManager cannot handle it
            viewModelScope.launch {
                _events.emit(UiEvent.OpenCustomTab(url))
            }
        }
    }

    // ---- Credits & Settings ----

    fun loadCredits() {
        viewModelScope.launch {
            _creditsState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.getCreditsOverview()
                .onSuccess { overview ->
                    _creditsState.update { it.copy(isLoading = false, overview = overview) }
                }
                .onFailure { err ->
                    _creditsState.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Unable to fetch credits")
                    }
                }
        }
    }

    fun switchPlan(plan: UserPlan) {
        viewModelScope.launch {
            repository.switchPlan(plan).onSuccess { overview ->
                _creditsState.update { it.copy(overview = overview) }
                _events.emit(UiEvent.ShowMessage("Switched to ${plan.displayName}"))
            }
        }
    }

    fun updateBaseUrl(url: String) {
        viewModelScope.launch {
            repository.setBaseUrl(url)
            val resolved = url.trim().ifBlank { BuildConfig.DEFAULT_BASE_URL }
            _events.emit(UiEvent.ShowMessage("Backend switched to: $resolved"))
            fetchSupabaseConfig(showToast = false)
            if (settings.value.isLoggedIn) {
                refreshSessionData()
            }
        }
    }

    fun updateDefaultDeveloperMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDefaultDeveloperMode(enabled)
        }
    }

    fun updateDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDarkThemeEnabled(enabled)
        }
    }

    fun emitMessage(text: String) {
        viewModelScope.launch {
            _events.emit(UiEvent.ShowMessage(text))
        }
    }

    private fun isBuildActive(status: BuildStatus): Boolean =
        status == BuildStatus.QUEUED || status == BuildStatus.IN_PROGRESS || status == BuildStatus.FIXING

    override fun onCleared() {
        stopPolling()
        super.onCleared()
    }
}
