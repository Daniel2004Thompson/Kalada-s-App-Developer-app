package com.example.data.api

import com.example.BuildConfig
import com.example.data.local.StudioPreferences
import com.example.data.local.StudioSettingsSnapshot
import com.example.data.model.AuthResponse
import com.example.data.model.BuildRun
import com.example.data.model.BuildType
import com.example.data.model.CreateProjectRequest
import com.example.data.model.CreditsOverview
import com.example.data.model.ExportZipResult
import com.example.data.model.GitHubConnection
import com.example.data.model.OtpFlowMode
import com.example.data.model.ProjectDetail
import com.example.data.model.ProjectSummary
import com.example.data.model.SupabaseConfigResponse
import com.example.data.model.UserPlan
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class ApiRepository(private val preferences: StudioPreferences) : ApiService {

    private var cachedSnapshot: StudioSettingsSnapshot = StudioSettingsSnapshot()
    private var cachedRealUrl: String = ""
    private var cachedSupabaseUrl: String = ""
    private var cachedRealService: RealApiService? = null

    val settingsFlow: Flow<StudioSettingsSnapshot> = preferences.settingsFlow

    suspend fun refreshSnapshot(): StudioSettingsSnapshot {
        val snap = preferences.settingsFlow.first()
        cachedSnapshot = snap
        return snap
    }

    fun updateCachedSnapshot(snapshot: StudioSettingsSnapshot) {
        cachedSnapshot = snapshot
    }

    private suspend fun activeService(): ApiService {
        val snap = refreshSnapshot()
        val rawUrl = snap.baseUrl.trim().ifBlank { BuildConfig.DEFAULT_BASE_URL }
        val url = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
            rawUrl
        } else {
            BuildConfig.DEFAULT_BASE_URL
        }
        val sbUrl = snap.supabaseUrl.trim().ifBlank { BuildConfig.SUPABASE_URL }
        val currentReal = cachedRealService
        if (currentReal != null && cachedRealUrl == url && cachedSupabaseUrl == sbUrl) {
            return currentReal
        }
        val created = RealApiService(
            baseUrl = url,
            supabaseUrl = sbUrl,
            tokenProvider = { cachedSnapshot.authToken },
            anonKeyProvider = { cachedSnapshot.effectiveAnonKey },
            publicKeyProvider = { cachedSnapshot.effectivePublicKey },
            githubTokenProvider = { cachedSnapshot.githubToken },
            githubUsernameProvider = { cachedSnapshot.githubUsername },
            pkceVerifierProvider = { cachedSnapshot.pendingPkceVerifier },
            onSavePkceVerifier = { verifier ->
                preferences.savePendingPkceVerifier(verifier)
                refreshSnapshot()
            },
            onGitHubConnectionDiscovered = { username, token ->
                preferences.saveGitHubConnection(username = username, token = token)
                refreshSnapshot()
            },
            onConfigDiscovered = { discoveredUrl, anonKey, publicKey ->
                preferences.saveSupabaseKeys(
                    supabaseUrl = discoveredUrl,
                    anonKey = anonKey,
                    publicKey = publicKey
                )
                refreshSnapshot()
            },
            onOAuthSessionDiscovered = { accessToken, refreshToken, email, displayName, githubUsername ->
                preferences.saveSession(
                    token = accessToken,
                    refreshToken = refreshToken,
                    email = email,
                    displayName = displayName,
                    githubUsername = githubUsername
                )
                refreshSnapshot()
            }
        )
        cachedRealUrl = url
        cachedSupabaseUrl = sbUrl
        cachedRealService = created
        return created
    }

    override suspend fun fetchProjectConfig(): Result<SupabaseConfigResponse> {
        val res = activeService().fetchProjectConfig()
        res.onSuccess { cfg ->
            preferences.saveSupabaseKeys(
                supabaseUrl = cfg.supabaseUrl,
                anonKey = cfg.anonKey,
                publicKey = cfg.publicKey ?: cfg.publishableKey
            )
            refreshSnapshot()
        }
        return res
    }

    override suspend fun register(
        email: String,
        password: String,
        displayName: String
    ): Result<AuthResponse> {
        val res = activeService().register(email, password, displayName)
        res.onSuccess { auth ->
            if (auth.token.isNotBlank() && !auth.requiresOtpVerification) {
                preferences.saveSession(
                    token = auth.token,
                    refreshToken = auth.refreshToken,
                    email = auth.user.email,
                    displayName = auth.user.displayName,
                    githubUsername = auth.github.username
                )
            }
        }
        return res
    }

    override suspend fun login(email: String, password: String): Result<AuthResponse> {
        val res = activeService().login(email, password)
        res.onSuccess { auth ->
            if (auth.token.isNotBlank() && !auth.requiresOtpVerification) {
                preferences.saveSession(
                    token = auth.token,
                    refreshToken = auth.refreshToken,
                    email = auth.user.email,
                    displayName = auth.user.displayName,
                    githubUsername = auth.github.username
                )
            }
        }
        return res
    }

    override suspend fun requestEmailOtpSignIn(email: String): Result<String> =
        activeService().requestEmailOtpSignIn(email)

    override suspend fun requestPasswordResetOtp(email: String): Result<String> =
        activeService().requestPasswordResetOtp(email)

    override suspend fun resendOtp(mode: OtpFlowMode, email: String): Result<String> =
        activeService().resendOtp(mode, email)

    override suspend fun verifyOtp(
        mode: OtpFlowMode,
        email: String,
        otpCode: String,
        newPassword: String?
    ): Result<AuthResponse> {
        val res = activeService().verifyOtp(mode, email, otpCode, newPassword)
        res.onSuccess { auth ->
            if (auth.token.isNotBlank()) {
                preferences.saveSession(
                    token = auth.token,
                    refreshToken = auth.refreshToken,
                    email = auth.user.email,
                    displayName = auth.user.displayName,
                    githubUsername = auth.github.username
                )
            }
        }
        return res
    }

    override suspend fun requestEmailChangeOtp(newEmail: String): Result<String> =
        activeService().requestEmailChangeOtp(newEmail)

    override suspend fun confirmEmailChangeOtp(newEmail: String, otpCode: String): Result<String> {
        val res = activeService().confirmEmailChangeOtp(newEmail, otpCode)
        res.onSuccess { confirmedEmail ->
            preferences.updateUserEmail(confirmedEmail)
        }
        return res
    }

    override suspend fun updatePassword(newPassword: String): Result<String> =
        activeService().updatePassword(newPassword)

    override suspend fun signOutRemote(): Result<Unit> =
        activeService().signOutRemote()

    override suspend fun getGitHubAuthUrl(): Result<String> = activeService().getGitHubAuthUrl()

    override suspend fun completeGitHubCallback(
        code: String?,
        username: String?,
        accessToken: String?,
        refreshToken: String?,
        providerToken: String?
    ): Result<GitHubConnection> {
        val res = activeService().completeGitHubCallback(
            code = code,
            username = username,
            accessToken = accessToken,
            refreshToken = refreshToken,
            providerToken = providerToken
        )
        res.onSuccess { conn ->
            if (conn.connected && !conn.username.isNullOrBlank()) {
                preferences.saveGitHubUsername(conn.username)
            }
        }
        return res
    }

    override suspend fun disconnectGitHub(): Result<GitHubConnection> {
        val res = activeService().disconnectGitHub()
        res.onSuccess {
            preferences.saveGitHubConnection(username = "", token = null)
            refreshSnapshot()
        }
        return res
    }

    override suspend fun getGitHubStatus(): Result<GitHubConnection> = activeService().getGitHubStatus()

    override suspend fun getProjects(): Result<List<ProjectSummary>> = activeService().getProjects()

    override suspend fun createProject(request: CreateProjectRequest): Result<ProjectDetail> =
        activeService().createProject(request)

    override suspend fun getProject(projectId: String): Result<ProjectDetail> =
        activeService().getProject(projectId)

    override suspend fun editProjectByChat(
        projectId: String,
        instruction: String
    ): Result<ProjectDetail> = activeService().editProjectByChat(projectId, instruction)

    override suspend fun getProjectBuilds(projectId: String): Result<List<BuildRun>> =
        activeService().getProjectBuilds(projectId)

    override suspend fun triggerBuild(projectId: String, buildType: BuildType): Result<BuildRun> =
        activeService().triggerBuild(projectId, buildType)

    override suspend fun exportProjectZip(projectId: String): Result<ExportZipResult> =
        activeService().exportProjectZip(projectId)

    override suspend fun getCreditsOverview(): Result<CreditsOverview> =
        activeService().getCreditsOverview()

    override suspend fun switchPlan(plan: UserPlan): Result<CreditsOverview> =
        activeService().switchPlan(plan)

    suspend fun signOut() {
        runCatching { activeService().signOutRemote() }
        preferences.clearSession()
    }

    suspend fun setBaseUrl(url: String) {
        preferences.setBaseUrl(url)
    }

    suspend fun setDefaultDeveloperMode(enabled: Boolean) {
        preferences.setDefaultDeveloperMode(enabled)
    }

    suspend fun setDarkThemeEnabled(enabled: Boolean) {
        preferences.setDarkThemeEnabled(enabled)
    }
}
