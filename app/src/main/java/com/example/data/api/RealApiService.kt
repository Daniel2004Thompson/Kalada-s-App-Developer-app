package com.example.data.api

import android.util.Base64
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONObject
import retrofit2.HttpException
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

class RealApiService(
    baseUrl: String,
    supabaseUrl: String,
    private val tokenProvider: () -> String,
    private val anonKeyProvider: () -> String,
    private val publicKeyProvider: () -> String,
    private val githubTokenProvider: () -> String = { "" },
    private val githubUsernameProvider: () -> String = { "" },
    private val pkceVerifierProvider: () -> String = { "" },
    private val onSavePkceVerifier: suspend (String) -> Unit = {},
    private val onGitHubConnectionDiscovered: suspend (username: String, token: String?) -> Unit = { _, _ -> },
    private val onConfigDiscovered: suspend (supabaseUrl: String?, anonKey: String?, publicKey: String?) -> Unit = { _, _, _ -> },
    private val onOAuthSessionDiscovered: suspend (
        accessToken: String,
        refreshToken: String?,
        email: String,
        displayName: String,
        githubUsername: String?
    ) -> Unit = { _, _, _, _, _ -> }
) : ApiService {

    private val normalizedEdgeUrl: String = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
    private val initialSupabaseUrl: String = supabaseUrl.trim().trimEnd('/')
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    @Volatile
    private var discoveredSupabaseUrl: String = ""

    @Volatile
    private var discoveredAnonKey: String = ""

    @Volatile
    private var discoveredPublicKey: String = ""

    @Volatile
    private var cachedAuthRetrofitUrl: String = ""

    @Volatile
    private var cachedAuthApi: SupabaseAuthApi? = null

    @Volatile
    private var cachedPkceVerifier: String = ""

    private fun effectiveSupabaseUrl(): String =
        discoveredSupabaseUrl.ifBlank { initialSupabaseUrl }.ifBlank { "https://oghstklcbedhwynweteg.supabase.co" }

    private fun effectiveAnonKey(): String =
        anonKeyProvider().ifBlank { discoveredAnonKey }

    private fun effectivePublicKey(): String =
        publicKeyProvider().ifBlank { discoveredPublicKey }

    private fun effectiveApiKey(): String =
        effectiveAnonKey().ifBlank { effectivePublicKey() }

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private fun buildClient(includeUserBearer: Boolean): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val userToken = tokenProvider()
                val apiKey = effectiveApiKey()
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

    private val edgeHttpClient: OkHttpClient by lazy {
        buildClient(includeUserBearer = true)
    }

    private val rawHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private val edgeApi: KaladaRetrofitApi by lazy {
        Retrofit.Builder()
            .baseUrl(normalizedEdgeUrl)
            .client(edgeHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(KaladaRetrofitApi::class.java)
    }

    private fun supabaseAuthApi(): SupabaseAuthApi {
        val authUrl = "${effectiveSupabaseUrl().trimEnd('/')}/auth/v1/"
        val existing = cachedAuthApi
        if (existing != null && cachedAuthRetrofitUrl == authUrl) {
            return existing
        }
        val created = Retrofit.Builder()
            .baseUrl(authUrl)
            .client(buildClient(includeUserBearer = true))
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SupabaseAuthApi::class.java)
        cachedAuthRetrofitUrl = authUrl
        cachedAuthApi = created
        return created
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
        val parsed = extractErrorMessage(raw)
        return parsed ?: "Request failed (${e.code()}): ${e.message()}"
    }

    private fun parseResponseError(response: Response<*>, fallback: String): String {
        val raw = try {
            response.errorBody()?.string().orEmpty()
        } catch (_: Exception) {
            ""
        }
        return extractErrorMessage(raw) ?: "$fallback (${response.code()})"
    }

    private fun extractErrorMessage(raw: String): String? {
        if (raw.isBlank()) return null
        return try {
            val json = JSONObject(raw)
            val nestedErr = json.optJSONObject("error")?.let { errObj ->
                errObj.optString("message").ifBlank { errObj.optString("msg") }
            }
            val msg = nestedErr.orEmpty()
                .ifBlank { json.optString("msg") }
                .ifBlank { json.optString("error_description") }
                .ifBlank { json.optString("message") }
                .ifBlank { json.optString("error") }
            msg.ifBlank { null }
        } catch (_: Exception) {
            raw.take(180)
        }
    }

    private fun extractFirstString(objects: List<JSONObject>, vararg keys: String): String? {
        for (obj in objects) {
            for (key in keys) {
                if (!obj.has(key) || obj.isNull(key)) continue
                val value = obj.optString(key).trim()
                if (value.isNotBlank() && value != "null") {
                    return value
                }
            }
        }
        return null
    }

    private fun collectCandidateObjects(root: JSONObject): List<JSONObject> {
        val list = mutableListOf(root)
        listOf("data", "config", "supabase", "keys", "env", "project", "session").forEach { nestedKey ->
            root.optJSONObject(nestedKey)?.let { nested ->
                list.add(nested)
                nested.optJSONObject("session")?.let { list.add(it) }
                nested.optJSONObject("user")?.let { list.add(it) }
            }
        }
        return list
    }

    private fun buildEdgeTargetUrl(relativePath: String): String {
        val base = normalizedEdgeUrl.trimEnd('/')
        val clean = relativePath.trim().trimStart('/')
        return if (clean.isBlank()) base else "$base/$clean"
    }

    private data class EdgeRawResult(
        val statusCode: Int,
        val isSuccessful: Boolean,
        val body: String,
        val errorMessage: String?
    )

    private sealed interface EdgeAttemptOutcome {
        data class Success(val body: String) : EdgeAttemptOutcome
        data class BusinessError(val message: String, val code: Int) : EdgeAttemptOutcome
        data class NotHandled(val message: String?, val code: Int) : EdgeAttemptOutcome
    }

    private suspend fun executeEdgeRequest(
        method: String,
        relativePath: String,
        jsonBody: JSONObject? = null
    ): EdgeRawResult = withContext(Dispatchers.IO) {
        val targetUrl = buildEdgeTargetUrl(relativePath)
        val reqBuilder = Request.Builder().url(targetUrl)
        if (method.equals("POST", ignoreCase = true)) {
            val payload = (jsonBody ?: JSONObject()).toString().toRequestBody(jsonMediaType)
            reqBuilder.post(payload)
        } else {
            reqBuilder.get()
        }
        edgeHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            EdgeRawResult(
                statusCode = resp.code,
                isSuccessful = resp.isSuccessful,
                body = text,
                errorMessage = if (!resp.isSuccessful) extractErrorMessage(text) else null
            )
        }
    }

    private suspend fun tryEdgePost(
        paths: List<String>,
        payload: JSONObject,
        actionName: String? = null
    ): EdgeAttemptOutcome {
        var lastError: String? = null
        var lastCode = 404
        for (path in paths) {
            val res = runCatching { executeEdgeRequest("POST", path, payload) }.getOrNull() ?: continue
            if (res.isSuccessful) {
                // Check if response JSON explicitly contains { error: "..." } or { ok: false }
                val errInSuccessBody = runCatching {
                    if (res.body.isBlank()) null else {
                        val json = JSONObject(res.body)
                        val hasError = (json.has("error") && !json.isNull("error")) ||
                            (json.has("ok") && !json.optBoolean("ok", true)) ||
                            (json.has("success") && !json.optBoolean("success", true))
                        if (hasError) extractErrorMessage(res.body) else null
                    }
                }.getOrNull()
                if (!errInSuccessBody.isNullOrBlank()) {
                    return EdgeAttemptOutcome.BusinessError(errInSuccessBody, res.statusCode)
                }
                return EdgeAttemptOutcome.Success(res.body)
            }
            lastCode = res.statusCode
            lastError = res.errorMessage ?: "HTTP ${res.statusCode}"
            if (res.statusCode !in listOf(404, 405, 501)) {
                val isMissingGatewayKey = res.statusCode == 401 &&
                    (lastError.contains("No API key", ignoreCase = true) ||
                        lastError.contains("Missing authorization", ignoreCase = true))
                if (!isMissingGatewayKey) {
                    return EdgeAttemptOutcome.BusinessError(lastError, res.statusCode)
                }
            }
        }
        if (!actionName.isNullOrBlank()) {
            val actionPayload = JSONObject(payload.toString()).apply {
                put("action", actionName)
            }
            val res = runCatching { executeEdgeRequest("POST", "", actionPayload) }.getOrNull()
            if (res != null) {
                if (res.isSuccessful) {
                    val errInBody = runCatching {
                        if (res.body.isBlank()) null else {
                            val json = JSONObject(res.body)
                            val hasError = (json.has("error") && !json.isNull("error")) ||
                                (json.has("ok") && !json.optBoolean("ok", true)) ||
                                (json.has("success") && !json.optBoolean("success", true))
                            if (hasError) extractErrorMessage(res.body) else null
                        }
                    }.getOrNull()
                    if (!errInBody.isNullOrBlank()) {
                        return EdgeAttemptOutcome.BusinessError(errInBody, res.statusCode)
                    }
                    return EdgeAttemptOutcome.Success(res.body)
                }
                lastCode = res.statusCode
                lastError = res.errorMessage ?: lastError
                if (res.statusCode !in listOf(404, 405, 501)) {
                    val isMissingGatewayKey = res.statusCode == 401 &&
                        (lastError?.contains("No API key", ignoreCase = true) == true ||
                            lastError?.contains("Missing authorization", ignoreCase = true) == true)
                    if (!isMissingGatewayKey) {
                        return EdgeAttemptOutcome.BusinessError(lastError ?: "Request failed", res.statusCode)
                    }
                }
            }
        }
        return EdgeAttemptOutcome.NotHandled(lastError, lastCode)
    }

    private fun parseConfigJson(raw: String): SupabaseConfigResponse {
        val root = JSONObject(raw)
        val candidates = collectCandidateObjects(root)
        val sbUrl = extractFirstString(
            candidates,
            "supabase_url",
            "supabaseUrl",
            "SUPABASE_URL",
            "project_url",
            "projectUrl",
            "url"
        )
        val edgeUrl = extractFirstString(
            candidates,
            "edge_function_url",
            "edgeFunctionUrl",
            "EDGE_FUNCTION_URL",
            "base_url",
            "baseUrl"
        )
        val anonKey = extractFirstString(
            candidates,
            "anon_key",
            "anonKey",
            "SUPABASE_ANON_KEY",
            "supabase_anon_key",
            "supabaseAnonKey",
            "api_key",
            "apiKey",
            "supabase_key",
            "supabaseKey"
        )
        val publicKey = extractFirstString(
            candidates,
            "public_key",
            "publicKey",
            "SUPABASE_PUBLIC_KEY",
            "supabase_public_key",
            "supabasePublicKey"
        )
        val publishableKey = extractFirstString(
            candidates,
            "publishable_key",
            "publishableKey",
            "SUPABASE_PUBLISHABLE_KEY",
            "supabase_publishable_key"
        )
        return SupabaseConfigResponse(
            supabaseUrl = sbUrl,
            edgeFunctionUrl = edgeUrl,
            anonKey = anonKey,
            publicKey = publicKey,
            publishableKey = publishableKey
        )
    }

    private fun parseFlexibleAuthJson(
        raw: String,
        fallbackEmail: String,
        fallbackName: String? = null
    ): AuthResponse {
        if (raw.isBlank()) {
            return AuthResponse(
                token = "",
                requiresOtpVerification = true,
                statusMessage = "Enter the 6-digit OTP code sent to $fallbackEmail.",
                user = UserProfile(
                    id = "",
                    email = fallbackEmail,
                    displayName = fallbackName?.takeIf { it.isNotBlank() }
                        ?: fallbackEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
                ),
                github = GitHubConnection(connected = false)
            )
        }
        val root = JSONObject(raw)
        val candidates = collectCandidateObjects(root)
        val token = extractFirstString(candidates, "token", "access_token", "accessToken", "jwt")
            .orEmpty()
        val refreshToken = extractFirstString(candidates, "refresh_token", "refreshToken")

        val userObj = root.optJSONObject("user")
            ?: root.optJSONObject("data")?.optJSONObject("user")
            ?: root
        val userMeta = userObj.optJSONObject("user_metadata")
        val email = userObj.optString("email").takeIf { it.isNotBlank() && it != "null" }
            ?: extractFirstString(candidates, "email")
            ?: fallbackEmail
        val displayName = userObj.optString("displayName").takeIf { it.isNotBlank() && it != "null" }
            ?: userObj.optString("display_name").takeIf { it.isNotBlank() && it != "null" }
            ?: userMeta?.optString("display_name")?.takeIf { it.isNotBlank() && it != "null" }
            ?: userMeta?.optString("full_name")?.takeIf { it.isNotBlank() && it != "null" }
            ?: userMeta?.optString("name")?.takeIf { it.isNotBlank() && it != "null" }
            ?: fallbackName?.takeIf { it.isNotBlank() }
            ?: email.substringBefore("@").replaceFirstChar { it.uppercase() }
        val userId = userObj.optString("id").takeIf { it.isNotBlank() && it != "null" }.orEmpty()

        val ghObj = root.optJSONObject("github") ?: root.optJSONObject("data")?.optJSONObject("github")
        val ghUsername = ghObj?.optString("username")?.takeIf { it.isNotBlank() && it != "null" }
            ?: userMeta?.optString("user_name")?.takeIf { it.isNotBlank() && it != "null" }
            ?: userMeta?.optString("preferred_username")?.takeIf { it.isNotBlank() && it != "null" }
        val ghConnected = ghObj?.optBoolean("connected", !ghUsername.isNullOrBlank())
            ?: !ghUsername.isNullOrBlank()

        val statusMessage = extractFirstString(candidates, "statusMessage", "status_message", "message", "msg")
        val requiresOtp = root.optBoolean("requiresOtpVerification", token.isBlank()) ||
            root.optBoolean("requires_otp", false) ||
            token.isBlank()

        return AuthResponse(
            token = token,
            refreshToken = refreshToken,
            requiresOtpVerification = requiresOtp,
            statusMessage = statusMessage ?: if (token.isBlank()) {
                "Enter the 6-digit OTP code sent to $email to confirm your account."
            } else null,
            user = UserProfile(
                id = userId,
                email = email,
                displayName = displayName
            ),
            github = GitHubConnection(
                connected = ghConnected,
                username = ghUsername
            )
        )
    }

    private suspend fun ensureProjectKeysLoaded(): Boolean {
        if (effectiveApiKey().isNotBlank()) return true
        fetchProjectConfig()
        return effectiveApiKey().isNotBlank()
    }

    private fun mapSupabaseAuth(
        res: SupabaseAuthResponse,
        fallbackEmail: String,
        fallbackName: String? = null
    ): AuthResponse {
        val token = res.accessToken.orEmpty()
        val email = res.user?.email ?: res.email ?: fallbackEmail
        val metaName = res.user?.userMetadata?.get("display_name")?.toString()
            ?: res.user?.userMetadata?.get("full_name")?.toString()
            ?: res.user?.userMetadata?.get("name")?.toString()
        val displayName = metaName?.takeIf { it.isNotBlank() }
            ?: fallbackName?.takeIf { it.isNotBlank() }
            ?: email.substringBefore("@").replaceFirstChar { it.uppercase() }
        val userId = res.user?.id?.takeIf { it.isNotBlank() } ?: res.id.orEmpty()
        val ghUsername = res.user?.userMetadata?.get("user_name")?.toString()
            ?: res.user?.userMetadata?.get("preferred_username")?.toString()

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
            github = GitHubConnection(
                connected = !ghUsername.isNullOrBlank(),
                username = ghUsername
            )
        )
    }

    override suspend fun fetchProjectConfig(): Result<SupabaseConfigResponse> = safeCall {
        val getPaths = listOf("config", "", "keys", "auth/config", "supabase/config", "env", "health")
        var lastError: String? = null
        var bestConfig: SupabaseConfigResponse? = null

        for (path in getPaths) {
            val res = runCatching { executeEdgeRequest("GET", path) }.getOrNull() ?: continue
            if (!res.isSuccessful) {
                lastError = res.errorMessage ?: "smooth-api/$path failed (${res.statusCode})"
                continue
            }
            if (res.body.isBlank()) continue
            val parsed = runCatching { parseConfigJson(res.body) }.getOrNull() ?: continue
            bestConfig = parsed
            val pub = parsed.publicKey ?: parsed.publishableKey
            if (!parsed.supabaseUrl.isNullOrBlank()) {
                discoveredSupabaseUrl = parsed.supabaseUrl.trimEnd('/')
            }
            if (!parsed.anonKey.isNullOrBlank()) {
                discoveredAnonKey = parsed.anonKey
            }
            if (!pub.isNullOrBlank()) {
                discoveredPublicKey = pub
            }
            if (!parsed.anonKey.isNullOrBlank() || !pub.isNullOrBlank() || !parsed.supabaseUrl.isNullOrBlank()) {
                onConfigDiscovered(parsed.supabaseUrl, parsed.anonKey, pub)
            }
            if (!parsed.anonKey.isNullOrBlank() || !pub.isNullOrBlank()) {
                return@safeCall parsed
            }
        }

        // Also check action-based config endpoint if GET paths didn't return keys
        if (effectiveApiKey().isBlank()) {
            val postConfig = tryEdgePost(emptyList(), JSONObject(), actionName = "config")
            if (postConfig is EdgeAttemptOutcome.Success && postConfig.body.isNotBlank()) {
                val parsed = runCatching { parseConfigJson(postConfig.body) }.getOrNull()
                if (parsed != null) {
                    bestConfig = parsed
                    val pub = parsed.publicKey ?: parsed.publishableKey
                    if (!parsed.supabaseUrl.isNullOrBlank()) discoveredSupabaseUrl = parsed.supabaseUrl.trimEnd('/')
                    if (!parsed.anonKey.isNullOrBlank()) discoveredAnonKey = parsed.anonKey
                    if (!pub.isNullOrBlank()) discoveredPublicKey = pub
                    if (!parsed.anonKey.isNullOrBlank() || !pub.isNullOrBlank() || !parsed.supabaseUrl.isNullOrBlank()) {
                        onConfigDiscovered(parsed.supabaseUrl, parsed.anonKey, pub)
                    }
                    if (!parsed.anonKey.isNullOrBlank() || !pub.isNullOrBlank()) {
                        return@safeCall parsed
                    }
                }
            }
        }

        bestConfig ?: throw IllegalStateException(
            lastError ?: "smooth-api did not return Supabase project keys"
        )
    }

    override suspend fun register(
        email: String,
        password: String,
        displayName: String
    ): Result<AuthResponse> = safeCall {
        val cleanEmail = email.trim()
        val cleanName = displayName.trim()
        val hasKey = ensureProjectKeysLoaded()

        val edgePayload = JSONObject().apply {
            put("email", cleanEmail)
            put("password", password)
            if (cleanName.isNotBlank()) {
                put("displayName", cleanName)
                put("display_name", cleanName)
                put("name", cleanName)
                put("data", JSONObject().put("display_name", cleanName))
            }
        }

        when (val edgeRes = tryEdgePost(listOf("auth/register", "auth/signup", "register", "signup"), edgePayload, "signup")) {
            is EdgeAttemptOutcome.Success -> return@safeCall parseFlexibleAuthJson(edgeRes.body, cleanEmail, cleanName)
            is EdgeAttemptOutcome.BusinessError -> throw IllegalStateException(edgeRes.message)
            is EdgeAttemptOutcome.NotHandled -> {
                if (!hasKey) {
                    throw IllegalStateException(edgeRes.message ?: "Could not reach smooth-api signup or fetch Supabase anon key.")
                }
            }
        }

        val metadata = if (cleanName.isNotBlank()) mapOf("display_name" to cleanName) else null
        val res = supabaseAuthApi().signUp(
            SupabaseSignUpRequest(
                email = cleanEmail,
                password = password,
                data = metadata
            )
        )
        mapSupabaseAuth(res, cleanEmail, cleanName)
    }

    override suspend fun login(email: String, password: String): Result<AuthResponse> = safeCall {
        val cleanEmail = email.trim()
        val hasKey = ensureProjectKeysLoaded()

        val edgePayload = JSONObject().apply {
            put("email", cleanEmail)
            put("password", password)
        }
        when (val edgeRes = tryEdgePost(listOf("auth/login", "auth/signin", "login", "signin"), edgePayload, "login")) {
            is EdgeAttemptOutcome.Success -> return@safeCall parseFlexibleAuthJson(edgeRes.body, cleanEmail)
            is EdgeAttemptOutcome.BusinessError -> throw IllegalStateException(edgeRes.message)
            is EdgeAttemptOutcome.NotHandled -> {
                if (!hasKey) {
                    throw IllegalStateException(edgeRes.message ?: "Could not reach smooth-api login or fetch Supabase anon key.")
                }
            }
        }

        val res = supabaseAuthApi().signInWithPassword(
            request = SupabaseSignInRequest(email = cleanEmail, password = password)
        )
        mapSupabaseAuth(res, cleanEmail)
    }

    override suspend fun requestEmailOtpSignIn(email: String): Result<String> = safeCall {
        val cleanEmail = email.trim()
        val hasKey = ensureProjectKeysLoaded()

        val edgePayload = JSONObject().apply {
            put("email", cleanEmail)
            put("create_user", true)
            put("type", "email")
        }
        when (val edgeRes = tryEdgePost(listOf("auth/otp", "auth/send-otp", "auth/signin-otp", "auth/login-otp", "otp"), edgePayload, "send_otp")) {
            is EdgeAttemptOutcome.Success -> {
                val msg = runCatching { extractErrorMessage(edgeRes.body) }.getOrNull()
                return@safeCall msg ?: "6-digit sign-in OTP sent to $cleanEmail."
            }
            is EdgeAttemptOutcome.BusinessError -> throw IllegalStateException(edgeRes.message)
            is EdgeAttemptOutcome.NotHandled -> {
                if (!hasKey) {
                    throw IllegalStateException(edgeRes.message ?: "Could not send sign-in OTP via smooth-api.")
                }
            }
        }

        val response = supabaseAuthApi().sendOtp(
            SupabaseOtpRequest(email = cleanEmail, createUser = true)
        )
        if (!response.isSuccessful) {
            throw IllegalStateException(parseResponseError(response, "Could not send sign-in OTP"))
        }
        "6-digit sign-in OTP sent to $cleanEmail."
    }

    override suspend fun requestPasswordResetOtp(email: String): Result<String> = safeCall {
        val cleanEmail = email.trim()
        val hasKey = ensureProjectKeysLoaded()

        val edgePayload = JSONObject().apply {
            put("email", cleanEmail)
            put("type", "recovery")
        }
        when (val edgeRes = tryEdgePost(listOf("auth/reset-password", "auth/forgot-password", "auth/recover", "reset-password"), edgePayload, "reset_password")) {
            is EdgeAttemptOutcome.Success -> {
                val msg = runCatching { extractErrorMessage(edgeRes.body) }.getOrNull()
                return@safeCall msg ?: "Password reset OTP sent to $cleanEmail."
            }
            is EdgeAttemptOutcome.BusinessError -> throw IllegalStateException(edgeRes.message)
            is EdgeAttemptOutcome.NotHandled -> {
                if (!hasKey) {
                    throw IllegalStateException(edgeRes.message ?: "Could not send password reset OTP via smooth-api.")
                }
            }
        }

        val response = supabaseAuthApi().recoverPassword(
            SupabaseRecoverRequest(email = cleanEmail)
        )
        if (!response.isSuccessful) {
            throw IllegalStateException(parseResponseError(response, "Could not send password reset OTP"))
        }
        "Password reset OTP sent to $cleanEmail."
    }

    override suspend fun resendOtp(mode: OtpFlowMode, email: String): Result<String> = safeCall {
        val cleanEmail = email.trim()
        val hasKey = ensureProjectKeysLoaded()

        val edgePayload = JSONObject().apply {
            put("email", cleanEmail)
            put("type", mode.supabaseType)
        }
        when (val edgeRes = tryEdgePost(listOf("auth/resend-otp", "auth/resend", "auth/otp/resend"), edgePayload, "resend_otp")) {
            is EdgeAttemptOutcome.Success -> {
                val msg = runCatching { extractErrorMessage(edgeRes.body) }.getOrNull()
                return@safeCall msg ?: "New OTP code sent to $cleanEmail."
            }
            is EdgeAttemptOutcome.BusinessError -> throw IllegalStateException(edgeRes.message)
            is EdgeAttemptOutcome.NotHandled -> {
                if (!hasKey) {
                    throw IllegalStateException(edgeRes.message ?: "Could not resend OTP via smooth-api.")
                }
            }
        }

        val response = supabaseAuthApi().resendOtp(
            SupabaseResendRequest(type = mode.supabaseType, email = cleanEmail)
        )
        if (!response.isSuccessful) {
            throw IllegalStateException(parseResponseError(response, "Could not resend OTP"))
        }
        "New OTP code sent to $cleanEmail."
    }

    override suspend fun verifyOtp(
        mode: OtpFlowMode,
        email: String,
        otpCode: String,
        newPassword: String?
    ): Result<AuthResponse> = safeCall {
        val cleanEmail = email.trim()
        val cleanCode = otpCode.trim()
        val hasKey = ensureProjectKeysLoaded()

        val edgePayload = JSONObject().apply {
            put("email", cleanEmail)
            put("token", cleanCode)
            put("otp", cleanCode)
            put("code", cleanCode)
            put("type", mode.supabaseType)
            if (mode == OtpFlowMode.PASSWORD_RESET && !newPassword.isNullOrBlank()) {
                put("newPassword", newPassword)
                put("new_password", newPassword)
                put("password", newPassword)
            }
        }
        when (val edgeRes = tryEdgePost(listOf("auth/verify-otp", "auth/verify", "auth/otp/verify", "verify-otp"), edgePayload, "verify_otp")) {
            is EdgeAttemptOutcome.Success -> {
                val parsed = parseFlexibleAuthJson(edgeRes.body, cleanEmail)
                // If recovery OTP verified via smooth-api returned a token and didn't update password yet, ensure update works if requested
                if (mode == OtpFlowMode.PASSWORD_RESET && !newPassword.isNullOrBlank() && parsed.token.isNotBlank() && hasKey) {
                    runCatching {
                        updatePasswordWithToken(parsed.token, newPassword)
                    }
                }
                return@safeCall parsed
            }
            is EdgeAttemptOutcome.BusinessError -> throw IllegalStateException(edgeRes.message)
            is EdgeAttemptOutcome.NotHandled -> {
                if (!hasKey) {
                    throw IllegalStateException(edgeRes.message ?: "Could not verify OTP via smooth-api.")
                }
            }
        }

        val verified = supabaseAuthApi().verifyOtp(
            SupabaseVerifyOtpRequest(
                type = mode.supabaseType,
                email = cleanEmail,
                token = cleanCode
            )
        )
        val auth = mapSupabaseAuth(verified, cleanEmail)
        if (mode == OtpFlowMode.PASSWORD_RESET && !newPassword.isNullOrBlank()) {
            val recoveryToken = auth.token
            if (recoveryToken.isBlank()) {
                throw IllegalStateException("OTP verified, but no session token was returned to update password.")
            }
            updatePasswordWithToken(recoveryToken, newPassword)
        }
        auth
    }

    private suspend fun updatePasswordWithToken(accessToken: String, newPassword: String) {
        val authUrl = "${effectiveSupabaseUrl().trimEnd('/')}/auth/v1/"
        val tempAuthApi = Retrofit.Builder()
            .baseUrl(authUrl)
            .client(
                OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        val apiKey = effectiveApiKey()
                        val req = chain.request().newBuilder().apply {
                            if (apiKey.isNotBlank()) addHeader("apikey", apiKey)
                            addHeader("Authorization", "Bearer $accessToken")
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

    override suspend fun requestEmailChangeOtp(newEmail: String): Result<String> = safeCall {
        val cleanNewEmail = newEmail.trim()
        val hasKey = ensureProjectKeysLoaded()

        val edgePayload = JSONObject().apply {
            put("email", cleanNewEmail)
            put("newEmail", cleanNewEmail)
            put("new_email", cleanNewEmail)
        }
        when (val edgeRes = tryEdgePost(listOf("auth/change-email", "auth/email/change", "auth/update-email", "change-email"), edgePayload, "change_email")) {
            is EdgeAttemptOutcome.Success -> {
                val msg = runCatching { extractErrorMessage(edgeRes.body) }.getOrNull()
                return@safeCall msg ?: "Email verification OTP sent to $cleanNewEmail."
            }
            is EdgeAttemptOutcome.BusinessError -> throw IllegalStateException(edgeRes.message)
            is EdgeAttemptOutcome.NotHandled -> {
                if (!hasKey) {
                    throw IllegalStateException(edgeRes.message ?: "Could not request email change OTP via smooth-api.")
                }
            }
        }

        supabaseAuthApi().updateUser(SupabaseUpdateUserRequest(email = cleanNewEmail))
        "Email verification OTP sent to $cleanNewEmail."
    }

    override suspend fun confirmEmailChangeOtp(newEmail: String, otpCode: String): Result<String> = safeCall {
        val cleanNewEmail = newEmail.trim()
        val cleanCode = otpCode.trim()
        val hasKey = ensureProjectKeysLoaded()

        val edgePayload = JSONObject().apply {
            put("email", cleanNewEmail)
            put("newEmail", cleanNewEmail)
            put("new_email", cleanNewEmail)
            put("token", cleanCode)
            put("otp", cleanCode)
            put("code", cleanCode)
            put("type", OtpFlowMode.EMAIL_CHANGE.supabaseType)
        }
        when (val edgeRes = tryEdgePost(listOf("auth/change-email/verify", "auth/email/verify", "auth/verify-otp"), edgePayload, "verify_email_change")) {
            is EdgeAttemptOutcome.Success -> {
                val parsed = parseFlexibleAuthJson(edgeRes.body, cleanNewEmail)
                if (parsed.token.isNotBlank()) {
                    onOAuthSessionDiscovered(
                        parsed.token,
                        parsed.refreshToken,
                        parsed.user.email,
                        parsed.user.displayName,
                        parsed.github.username
                    )
                }
                return@safeCall parsed.user.email
            }
            is EdgeAttemptOutcome.BusinessError -> throw IllegalStateException(edgeRes.message)
            is EdgeAttemptOutcome.NotHandled -> {
                if (!hasKey) {
                    throw IllegalStateException(edgeRes.message ?: "Could not verify email change OTP via smooth-api.")
                }
            }
        }

        val res = supabaseAuthApi().verifyOtp(
            SupabaseVerifyOtpRequest(
                type = OtpFlowMode.EMAIL_CHANGE.supabaseType,
                email = cleanNewEmail,
                token = cleanCode
            )
        )
        val confirmedEmail = res.user?.email ?: res.email ?: cleanNewEmail
        val newToken = res.accessToken
        if (!newToken.isNullOrBlank()) {
            val name = res.user?.userMetadata?.get("display_name")?.toString()
                ?: confirmedEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
            onOAuthSessionDiscovered(newToken, res.refreshToken, confirmedEmail, name, null)
        }
        confirmedEmail
    }

    override suspend fun updatePassword(newPassword: String): Result<String> = safeCall {
        val hasKey = ensureProjectKeysLoaded()

        val edgePayload = JSONObject().apply {
            put("password", newPassword)
            put("newPassword", newPassword)
            put("new_password", newPassword)
        }
        when (val edgeRes = tryEdgePost(listOf("auth/update-password", "auth/password", "update-password"), edgePayload, "update_password")) {
            is EdgeAttemptOutcome.Success -> {
                val msg = runCatching { extractErrorMessage(edgeRes.body) }.getOrNull()
                return@safeCall msg ?: "Password updated successfully."
            }
            is EdgeAttemptOutcome.BusinessError -> throw IllegalStateException(edgeRes.message)
            is EdgeAttemptOutcome.NotHandled -> {
                if (!hasKey) {
                    throw IllegalStateException(edgeRes.message ?: "Could not update password via smooth-api.")
                }
            }
        }

        supabaseAuthApi().updateUser(SupabaseUpdateUserRequest(password = newPassword))
        "Password updated successfully."
    }

    override suspend fun signOutRemote(): Result<Unit> = safeCall {
        if (tokenProvider().isNotBlank() && effectiveApiKey().isNotBlank()) {
            supabaseAuthApi().logout()
        }
    }

    private fun generatePkcePair(): Pair<String, String> {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        val flags = Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP
        val verifier = Base64.encodeToString(bytes, flags)
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        val challenge = Base64.encodeToString(digest, flags)
        return verifier to challenge
    }

    override suspend fun getGitHubAuthUrl(): Result<String> = safeCall {
        runCatching { ensureProjectKeysLoaded() }
        val (verifier, challenge) = generatePkcePair()
        cachedPkceVerifier = verifier
        onSavePkceVerifier(verifier)

        val encodedRedirect = URLEncoder.encode("kaladaappdeveloper://github-connected", "UTF-8")
        val scopes = URLEncoder.encode("repo workflow read:user", "UTF-8")
        "${effectiveSupabaseUrl().trimEnd('/')}/auth/v1/authorize" +
            "?provider=github" +
            "&scopes=$scopes" +
            "&redirect_to=$encodedRedirect" +
            "&code_challenge=$challenge" +
            "&code_challenge_method=s256"
    }

    private suspend fun fetchGitHubUserProfile(providerToken: String): Pair<String?, String?> =
        withContext(Dispatchers.IO) {
            try {
                val req = Request.Builder()
                    .url("https://api.github.com/user")
                    .addHeader("Authorization", "Bearer $providerToken")
                    .addHeader("Accept", "application/vnd.github+json")
                    .build()
                rawHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext null to null
                    val body = resp.body?.string().orEmpty()
                    if (body.isBlank()) return@withContext null to null
                    val json = JSONObject(body)
                    val login = json.optString("login").takeIf { it.isNotBlank() && it != "null" }
                    val avatar = json.optString("avatar_url").takeIf { it.isNotBlank() && it != "null" }
                    login to avatar
                }
            } catch (_: Exception) {
                null to null
            }
        }

    private suspend fun fetchSupabaseUserWithToken(accessToken: String): Triple<String?, String?, String?> =
        withContext(Dispatchers.IO) {
            val apiKey = effectiveApiKey()
            if (apiKey.isBlank()) return@withContext Triple(null, null, null)
            try {
                val req = Request.Builder()
                    .url("${effectiveSupabaseUrl().trimEnd('/')}/auth/v1/user")
                    .addHeader("apikey", apiKey)
                    .addHeader("Authorization", "Bearer $accessToken")
                    .addHeader("Accept", "application/json")
                    .build()
                rawHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext Triple(null, null, null)
                    val body = resp.body?.string().orEmpty()
                    if (body.isBlank()) return@withContext Triple(null, null, null)
                    val json = JSONObject(body)
                    val email = json.optString("email").takeIf { it.isNotBlank() && it != "null" }
                    val meta = json.optJSONObject("user_metadata")
                    val ghHandle = meta?.optString("user_name")?.takeIf { it.isNotBlank() && it != "null" }
                        ?: meta?.optString("preferred_username")?.takeIf { it.isNotBlank() && it != "null" }
                    val displayName = meta?.optString("full_name")?.takeIf { it.isNotBlank() && it != "null" }
                        ?: meta?.optString("name")?.takeIf { it.isNotBlank() && it != "null" }
                        ?: ghHandle
                    Triple(email, displayName, ghHandle)
                }
            } catch (_: Exception) {
                Triple(null, null, null)
            }
        }

    private suspend fun exchangeSupabasePkceCode(code: String, verifier: String): JSONObject =
        withContext(Dispatchers.IO) {
            val apiKey = effectiveApiKey()
            val payload = JSONObject().apply {
                put("auth_code", code)
                put("code_verifier", verifier)
            }.toString().toRequestBody(jsonMediaType)
            val req = Request.Builder()
                .url("${effectiveSupabaseUrl().trimEnd('/')}/auth/v1/token?grant_type=pkce")
                .post(payload)
                .apply {
                    addHeader("Accept", "application/json")
                    if (apiKey.isNotBlank()) {
                        addHeader("apikey", apiKey)
                        addHeader("Authorization", "Bearer $apiKey")
                    }
                }
                .build()
            rawHttpClient.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val err = extractErrorMessage(text) ?: "GitHub OAuth PKCE exchange failed (${resp.code})"
                    throw IllegalStateException(err)
                }
                JSONObject(text)
            }
        }

    override suspend fun completeGitHubCallback(
        code: String?,
        username: String?,
        accessToken: String?,
        refreshToken: String?,
        providerToken: String?
    ): Result<GitHubConnection> = safeCall {
        runCatching { ensureProjectKeysLoaded() }

        var resolvedAccessToken = accessToken?.takeIf { it.isNotBlank() }
        var resolvedRefreshToken = refreshToken?.takeIf { it.isNotBlank() }
        var resolvedProviderToken = providerToken?.takeIf { it.isNotBlank() }
        var resolvedUsername = username?.takeIf { it.isNotBlank() }
        var resolvedAvatar: String? = null
        var sbEmail: String? = null
        var sbDisplayName: String? = null

        // Path 1: PKCE ?code=... returned from GitHub/Supabase OAuth redirect
        if (resolvedAccessToken == null && !code.isNullOrBlank()) {
            val verifier = pkceVerifierProvider().ifBlank { cachedPkceVerifier }
            if (verifier.isBlank()) {
                throw IllegalStateException("GitHub OAuth session expired before callback. Please tap Connect GitHub again.")
            }
            val tokenJson = exchangeSupabasePkceCode(code, verifier)
            cachedPkceVerifier = ""
            onSavePkceVerifier("")

            val candidates = collectCandidateObjects(tokenJson)
            resolvedAccessToken = extractFirstString(candidates, "access_token", "accessToken")
            resolvedRefreshToken = extractFirstString(candidates, "refresh_token", "refreshToken")
            resolvedProviderToken = extractFirstString(candidates, "provider_token", "providerToken")

            val userObj = tokenJson.optJSONObject("user")
            if (userObj != null) {
                sbEmail = userObj.optString("email").takeIf { it.isNotBlank() && it != "null" }
                val meta = userObj.optJSONObject("user_metadata")
                val ghHandle = meta?.optString("user_name")?.takeIf { it.isNotBlank() && it != "null" }
                    ?: meta?.optString("preferred_username")?.takeIf { it.isNotBlank() && it != "null" }
                if (resolvedUsername.isNullOrBlank() && !ghHandle.isNullOrBlank()) {
                    resolvedUsername = ghHandle
                }
                sbDisplayName = meta?.optString("full_name")?.takeIf { it.isNotBlank() && it != "null" }
                    ?: meta?.optString("name")?.takeIf { it.isNotBlank() && it != "null" }
                    ?: ghHandle
            }
        }

        // Resolve live GitHub profile directly from api.github.com if provider_token is present
        if (!resolvedProviderToken.isNullOrBlank()) {
            val (ghLogin, ghAvatar) = fetchGitHubUserProfile(resolvedProviderToken)
            if (!ghLogin.isNullOrBlank()) resolvedUsername = ghLogin
            if (!ghAvatar.isNullOrBlank()) resolvedAvatar = ghAvatar
        }

        // Resolve Supabase user profile + persist session if access_token is present
        if (!resolvedAccessToken.isNullOrBlank()) {
            if (sbEmail.isNullOrBlank() || resolvedUsername.isNullOrBlank()) {
                val (fetchedEmail, fetchedName, fetchedHandle) = fetchSupabaseUserWithToken(resolvedAccessToken)
                if (sbEmail.isNullOrBlank()) sbEmail = fetchedEmail
                if (sbDisplayName.isNullOrBlank()) sbDisplayName = fetchedName
                if (resolvedUsername.isNullOrBlank() && !fetchedHandle.isNullOrBlank()) {
                    resolvedUsername = fetchedHandle
                }
            }
            val finalEmail = sbEmail ?: "${resolvedUsername ?: "github"}@users.noreply.github.com"
            val finalName = sbDisplayName ?: resolvedUsername ?: "GitHub Builder"
            onOAuthSessionDiscovered(
                resolvedAccessToken,
                resolvedRefreshToken,
                finalEmail,
                finalName,
                resolvedUsername
            )
        }

        val finalUsername = resolvedUsername ?: "github-user"
        if (!resolvedAccessToken.isNullOrBlank() || !resolvedProviderToken.isNullOrBlank() || !username.isNullOrBlank()) {
            onGitHubConnectionDiscovered(finalUsername, resolvedProviderToken)
            return@safeCall GitHubConnection(
                connected = true,
                username = finalUsername,
                avatarUrl = resolvedAvatar
            )
        }

        throw IllegalStateException("GitHub OAuth did not return an authorization code or access token.")
    }

    override suspend fun disconnectGitHub(): Result<GitHubConnection> = safeCall {
        cachedPkceVerifier = ""
        onSavePkceVerifier("")
        GitHubConnection(connected = false, username = null)
    }

    override suspend fun getGitHubStatus(): Result<GitHubConnection> = safeCall {
        val savedToken = githubTokenProvider()
        if (savedToken.isNotBlank()) {
            val (login, avatar) = fetchGitHubUserProfile(savedToken)
            if (!login.isNullOrBlank()) {
                return@safeCall GitHubConnection(
                    connected = true,
                    username = login,
                    avatarUrl = avatar
                )
            }
        }
        val savedUser = githubUsernameProvider()
        if (tokenProvider().isNotBlank() && effectiveApiKey().isNotBlank()) {
            val userDto = runCatching { supabaseAuthApi().getUser() }.getOrNull()
            val ghMeta = userDto?.userMetadata?.get("user_name")?.toString()
                ?: userDto?.userMetadata?.get("preferred_username")?.toString()
            if (!ghMeta.isNullOrBlank()) {
                return@safeCall GitHubConnection(connected = true, username = ghMeta)
            }
        }
        GitHubConnection(
            connected = savedUser.isNotBlank(),
            username = savedUser.ifBlank { null }
        )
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
