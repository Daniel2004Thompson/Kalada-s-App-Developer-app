package com.example.data.api

import com.example.data.model.AuthResponse
import com.example.data.model.BuildRun
import com.example.data.model.BuildType
import com.example.data.model.CreateProjectRequest
import com.example.data.model.CreditsOverview
import com.example.data.model.EditProjectRequest
import com.example.data.model.ExportZipResult
import com.example.data.model.GitHubConnection
import com.example.data.model.OtpFlowMode
import com.example.data.model.ProjectDetail
import com.example.data.model.ProjectSummary
import com.example.data.model.SupabaseAuthResponse
import com.example.data.model.SupabaseConfigResponse
import com.example.data.model.SupabaseOtpRequest
import com.example.data.model.SupabaseRecoverRequest
import com.example.data.model.SupabaseResendRequest
import com.example.data.model.SupabaseSignInRequest
import com.example.data.model.SupabaseSignUpRequest
import com.example.data.model.SupabaseUpdateUserRequest
import com.example.data.model.SupabaseVerifyOtpRequest
import com.example.data.model.TriggerBuildRequest
import com.example.data.model.UserPlan
import com.example.data.model.UserProfile
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONObject
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class RealApiService(
    baseUrl: String,
    supabaseUrl: String,
    private val tokenProvider: () -> String,
    private val anonKeyProvider: () -> String,
    private val publicKeyProvider: () -> String
) : ApiService {

    private val normalizedEdgeUrl: String = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
    private val normalizedAuthUrl: String = run {
        val base = supabaseUrl.trimEnd('/')
        "$base/auth/v1/"
    }

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private fun buildClient(includeUserBearer: Boolean): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val userToken = tokenProvider()
                val apiKey = anonKeyProvider().ifBlank { publicKeyProvider() }
                val bearer = when {
                    includeUserBearer && userToken.isNotBlank() -> userToken
                    apiKey.isNotBlank() -> apiKey
                    else -> ""
                }
                val req = chain.request().newBuilder().apply {
                    addHeader("Accept", "application/json")
                    if (apiKey.isNotBlank()) {
                        addHeader("apikey", apiKey)
                    }
                    if (bearer.isNotBlank()) {
                        addHeader("Authorization", "Bearer $bearer")
                    }
                }.build()
                chain.proceed(req)
            }
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                }
            )
            .build()
    }

    private val edgeApi: KaladaRetrofitApi by lazy {
        Retrofit.Builder()
            .baseUrl(normalizedEdgeUrl)
            .client(buildClient(includeUserBearer = true))
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(KaladaRetrofitApi::class.java)
    }

    private val supabaseAuthApi: SupabaseAuthApi by lazy {
        Retrofit.Builder()
            .baseUrl(normalizedAuthUrl)
            .client(buildClient(includeUserBearer = true))
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SupabaseAuthApi::class.java)
    }

    private suspend inline fun <T> safeCall(crossinline block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: HttpException) {
            Result.failure(Exception(parseHttpError(e)))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseHttpError(e: HttpException): String {
        val raw = try {
            e.response()?.errorBody()?.string().orEmpty()
        } catch (_: Exception) {
            ""
        }
        if (raw.isNotBlank()) {
            try {
                val json = JSONObject(raw)
                val msg = json.optString("msg")
                    .ifBlank { json.optString("error_description") }
                    .ifBlank { json.optString("message") }
                    .ifBlank { json.optString("error") }
                if (msg.isNotBlank()) return msg
            } catch (_: Exception) {
                return raw.take(180)
            }
        }
        return "Request failed (${e.code()}): ${e.message()}"
    }

    private suspend fun ensureProjectKeysLoaded() {
        if (anonKeyProvider().isBlank() && publicKeyProvider().isBlank()) {
            // Try loading public/anon keys from the user's smooth-api Edge Function
            try {
                edgeApi.getProjectConfig()
            } catch (_: Exception) {
                // Handled downstream if Supabase Auth responds 401 No API key found
            }
        }
    }

    private fun mapSupabaseAuth(
        res: SupabaseAuthResponse,
        fallbackEmail: String,
        fallbackName: String? = null
    ): AuthResponse {
        val token = res.accessToken.orEmpty()
        val email = res.user?.email ?: res.email ?: fallbackEmail
        val metaName = res.user?.userMetadata?.get("display_name")?.toString()
        val displayName = metaName?.takeIf { it.isNotBlank() }
            ?: fallbackName?.takeIf { it.isNotBlank() }
            ?: email.substringBefore("@").replaceFirstChar { it.uppercase() }
        val userId = res.user?.id?.takeIf { it.isNotBlank() } ?: res.id.orEmpty()

        return AuthResponse(
            token = token,
            refreshToken = res.refreshToken,
            requiresOtpVerification = token.isBlank(),
            statusMessage = if (token.isBlank()) {
                "Enter the 6-digit OTP code sent to $email to confirm your account."
            } else null,
            user = UserProfile(
                id = userId,
                email = email,
                displayName = displayName
            ),
            github = GitHubConnection(connected = false)
        )
    }

    override suspend fun fetchProjectConfig(): Result<SupabaseConfigResponse> = safeCall {
        edgeApi.getProjectConfig()
    }

    override suspend fun register(
        email: String,
        password: String,
        displayName: String
    ): Result<AuthResponse> = safeCall {
        ensureProjectKeysLoaded()
        val metadata = if (displayName.isNotBlank()) mapOf("display_name" to displayName.trim()) else null
        val res = supabaseAuthApi.signUp(
            SupabaseSignUpRequest(
                email = email.trim(),
                password = password,
                data = metadata
            )
        )
        mapSupabaseAuth(res, email.trim(), displayName)
    }

    override suspend fun login(email: String, password: String): Result<AuthResponse> = safeCall {
        ensureProjectKeysLoaded()
        val res = supabaseAuthApi.signInWithPassword(
            request = SupabaseSignInRequest(email = email.trim(), password = password)
        )
        mapSupabaseAuth(res, email.trim())
    }

    override suspend fun requestEmailOtpSignIn(email: String): Result<String> = safeCall {
        ensureProjectKeysLoaded()
        supabaseAuthApi.sendOtp(SupabaseOtpRequest(email = email.trim(), createUser = true))
        "6-digit sign-in OTP sent to ${email.trim()}."
    }

    override suspend fun requestPasswordResetOtp(email: String): Result<String> = safeCall {
        ensureProjectKeysLoaded()
        supabaseAuthApi.recoverPassword(SupabaseRecoverRequest(email = email.trim()))
        "Password reset OTP sent to ${email.trim()}."
    }

    override suspend fun resendOtp(mode: OtpFlowMode, email: String): Result<String> = safeCall {
        ensureProjectKeysLoaded()
        supabaseAuthApi.resendOtp(
            SupabaseResendRequest(type = mode.supabaseType, email = email.trim())
        )
        "New OTP code sent to ${email.trim()}."
    }

    override suspend fun verifyOtp(
        mode: OtpFlowMode,
        email: String,
        otpCode: String,
        newPassword: String?
    ): Result<AuthResponse> = safeCall {
        ensureProjectKeysLoaded()
        val verified = supabaseAuthApi.verifyOtp(
            SupabaseVerifyOtpRequest(
                type = mode.supabaseType,
                email = email.trim(),
                token = otpCode.trim()
            )
        )
        val auth = mapSupabaseAuth(verified, email.trim())
        if (mode == OtpFlowMode.PASSWORD_RESET && !newPassword.isNullOrBlank()) {
            val recoveryToken = auth.token
            if (recoveryToken.isBlank()) {
                throw IllegalStateException("OTP verified, but no session token was returned to update password.")
            }
            // Update password using the newly issued recovery session token
            val tempAuthApi = Retrofit.Builder()
                .baseUrl(normalizedAuthUrl)
                .client(
                    OkHttpClient.Builder()
                        .addInterceptor { chain ->
                            val apiKey = anonKeyProvider().ifBlank { publicKeyProvider() }
                            val req = chain.request().newBuilder().apply {
                                if (apiKey.isNotBlank()) addHeader("apikey", apiKey)
                                addHeader("Authorization", "Bearer $recoveryToken")
                                addHeader("Accept", "application/json")
                            }.build()
                            chain.proceed(req)
                        }
                        .build()
                )
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(SupabaseAuthApi::class.java)
            tempAuthApi.updateUser(SupabaseUpdateUserRequest(password = newPassword))
        }
        auth
    }

    override suspend fun requestEmailChangeOtp(newEmail: String): Result<String> = safeCall {
        ensureProjectKeysLoaded()
        supabaseAuthApi.updateUser(SupabaseUpdateUserRequest(email = newEmail.trim()))
        "Email verification OTP sent to ${newEmail.trim()}."
    }

    override suspend fun confirmEmailChangeOtp(newEmail: String, otpCode: String): Result<String> = safeCall {
        ensureProjectKeysLoaded()
        val res = supabaseAuthApi.verifyOtp(
            SupabaseVerifyOtpRequest(
                type = OtpFlowMode.EMAIL_CHANGE.supabaseType,
                email = newEmail.trim(),
                token = otpCode.trim()
            )
        )
        res.user?.email ?: newEmail.trim()
    }

    override suspend fun updatePassword(newPassword: String): Result<String> = safeCall {
        ensureProjectKeysLoaded()
        supabaseAuthApi.updateUser(SupabaseUpdateUserRequest(password = newPassword))
        "Password updated successfully."
    }

    override suspend fun signOutRemote(): Result<Unit> = safeCall {
        if (tokenProvider().isNotBlank()) {
            supabaseAuthApi.logout()
        }
    }

    override suspend fun getGitHubAuthUrl(): Result<String> = safeCall {
        edgeApi.getGitHubAuthUrl().authUrl
    }

    override suspend fun completeGitHubCallback(
        code: String?,
        username: String?
    ): Result<GitHubConnection> = safeCall {
        edgeApi.completeGitHubCallback(code = code, username = username)
    }

    override suspend fun disconnectGitHub(): Result<GitHubConnection> = safeCall {
        edgeApi.disconnectGitHub()
    }

    override suspend fun getGitHubStatus(): Result<GitHubConnection> = safeCall {
        edgeApi.getGitHubStatus()
    }

    override suspend fun getProjects(): Result<List<ProjectSummary>> = safeCall {
        edgeApi.getProjects()
    }

    override suspend fun createProject(request: CreateProjectRequest): Result<ProjectDetail> = safeCall {
        edgeApi.createProject(request)
    }

    override suspend fun getProject(projectId: String): Result<ProjectDetail> = safeCall {
        edgeApi.getProject(projectId)
    }

    override suspend fun editProjectByChat(
        projectId: String,
        instruction: String
    ): Result<ProjectDetail> = safeCall {
        edgeApi.editProjectByChat(projectId, EditProjectRequest(instruction = instruction))
    }

    override suspend fun getProjectBuilds(projectId: String): Result<List<BuildRun>> = safeCall {
        edgeApi.getProjectBuilds(projectId)
    }

    override suspend fun triggerBuild(projectId: String, buildType: BuildType): Result<BuildRun> = safeCall {
        edgeApi.triggerBuild(projectId, TriggerBuildRequest(buildType = buildType))
    }

    override suspend fun exportProjectZip(projectId: String): Result<ExportZipResult> = safeCall {
        edgeApi.exportProjectZip(projectId)
    }

    override suspend fun getCreditsOverview(): Result<CreditsOverview> = safeCall {
        edgeApi.getCreditsOverview()
    }

    override suspend fun switchPlan(plan: UserPlan): Result<CreditsOverview> {
        return getCreditsOverview()
    }
}
