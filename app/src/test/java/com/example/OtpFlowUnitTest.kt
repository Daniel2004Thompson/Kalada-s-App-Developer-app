package com.example

import com.example.data.api.RealApiService
import com.example.data.model.OtpFlowMode
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OtpFlowUnitTest {

    private lateinit var server: HttpServer
    private lateinit var baseHost: String
    private val recordedRequests = CopyOnWriteArrayList<String>()
    private val recordedApiKeys = CopyOnWriteArrayList<String>()
    private val recordedAuthHeaders = CopyOnWriteArrayList<String>()

    private var edgeHandlesAuth = false
    private var signUpIdentitiesEmpty = false
    private var publishableKeyOnly = false
    private var catchAllConfigOnEdgePost = false
    private var edgeReturns400MissingAction = false
    private var edgeReturnsCamelCaseSendOtp = false
    private var supabaseJsOtpResult = false
    private var genericCatchAll200 = false
    private var resendReturns422 = false

    @Before
    fun setUp() {
        recordedRequests.clear()
        recordedApiKeys.clear()
        recordedAuthHeaders.clear()
        edgeHandlesAuth = false
        signUpIdentitiesEmpty = false
        publishableKeyOnly = false
        catchAllConfigOnEdgePost = false
        edgeReturns400MissingAction = false
        edgeReturnsCamelCaseSendOtp = false
        supabaseJsOtpResult = false
        genericCatchAll200 = false
        resendReturns422 = false

        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        baseHost = "http://127.0.0.1:${server.address.port}"

        server.createContext("/") { exchange ->
            val path = exchange.requestURI.path
            val method = exchange.requestMethod
            val bodyText = exchange.requestBody.bufferedReader().readText()
            val apiKeyHeader = exchange.requestHeaders.getFirst("apikey").orEmpty()
            val authHeader = exchange.requestHeaders.getFirst("Authorization").orEmpty()
            recordedRequests.add("$method $path | $bodyText")
            if (apiKeyHeader.isNotBlank()) recordedApiKeys.add(apiKeyHeader)
            recordedAuthHeaders.add("$method $path => $authHeader")

            fun respond(code: Int, json: String) {
                val bytes = json.toByteArray()
                exchange.responseHeaders.add("Content-Type", "application/json")
                exchange.sendResponseHeaders(code, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }

            fun configJson(): String = if (publishableKeyOnly) {
                """{"supabase_url":"$baseHost","public_key":"sb_publishable_only_abc"}"""
            } else {
                """{"supabase_url":"$baseHost","anon_key":"test-anon-key-123","public_key":"sb_publishable_abc"}"""
            }

            fun expectedKey(): String = if (publishableKeyOnly) "sb_publishable_only_abc" else "test-anon-key-123"

            when {
                path == "/smooth-api/config" -> {
                    respond(200, configJson())
                }

                path == "/smooth-api/auth/signup" || path == "/smooth-api/auth/register" -> {
                    if (catchAllConfigOnEdgePost) {
                        respond(200, configJson())
                    } else if (edgeHandlesAuth) {
                        respond(
                            200,
                            """{"error":false,"requiresOtpVerification":true,"message":"OTP sent via smooth-api signup","user":{"id":"u1","email":"daniel@example.com"}}"""
                        )
                    } else {
                        respond(404, """{"error":"Not found"}""")
                    }
                }

                path == "/smooth-api/auth/login" -> {
                    if (catchAllConfigOnEdgePost) {
                        respond(200, configJson())
                    } else if (edgeHandlesAuth) {
                        respond(
                            200,
                            """{"error":false,"otpSent":true,"token":"temp-token","message":"2FA OTP sent to your email","user":{"id":"u1","email":"daniel@example.com"}}"""
                        )
                    } else {
                        respond(404, """{"error":"Not found"}""")
                    }
                }

                path == "/smooth-api/auth/otp" || path == "/smooth-api/send-otp" || path == "/smooth-api/" || path == "/smooth-api" -> {
                    if (supabaseJsOtpResult && path == "/smooth-api/auth/otp") {
                        respond(200, """{"data":{"user":null,"session":null},"error":null}""")
                    } else if (genericCatchAll200) {
                        respond(200, """{"service":"smooth-api","status":"healthy"}""")
                    } else if (edgeReturnsCamelCaseSendOtp) {
                        if ((path == "/smooth-api/" || path == "/smooth-api") && bodyText.contains("\"action\":\"sendOtp\"")) {
                            respond(200, """{"data":{"user":null,"session":null},"error":null}""")
                        } else {
                            respond(400, """{"error":"Unknown action"}""")
                        }
                    } else if (edgeReturns400MissingAction) {
                        if (path == "/smooth-api/auth/otp" || path == "/smooth-api/send-otp" || !bodyText.contains("send-otp")) {
                            respond(400, """{"error":"Unknown action"}""")
                        } else {
                            respond(200, """{"ok":true,"message":"OTP sent via action"}""")
                        }
                    } else if (catchAllConfigOnEdgePost) {
                        respond(200, configJson())
                    } else if (edgeHandlesAuth) {
                        respond(200, """{"ok":true,"message":"Edge sign-in OTP dispatched"}""")
                    } else {
                        respond(404, """{"error":"Not found"}""")
                    }
                }

                path == "/auth/v1/signup" -> {
                    if (apiKeyHeader != expectedKey()) {
                        respond(401, """{"message":"No API key found in request"}""")
                    } else if (authHeader.contains("sb_publishable_")) {
                        respond(401, """{"message":"Invalid JWT: publishable key cannot be used as Bearer"}""")
                    } else if (signUpIdentitiesEmpty) {
                        respond(200, """{"id":"u1","email":"daniel@example.com","identities":[]}""")
                    } else {
                        respond(200, """{"id":"u1","email":"daniel@example.com","identities":[{"id":"id1"}]}""")
                    }
                }

                path == "/auth/v1/resend" -> {
                    if (apiKeyHeader != expectedKey()) {
                        respond(401, """{"message":"No API key found in request"}""")
                    } else if (resendReturns422) {
                        respond(422, """{"msg":"For security purposes, you can only request this after 60 seconds"}""")
                    } else {
                        respond(200, """{}""")
                    }
                }

                path == "/auth/v1/otp" -> {
                    if (apiKeyHeader != expectedKey()) {
                        respond(401, """{"message":"No API key found in request"}""")
                    } else if (authHeader.contains("sb_publishable_")) {
                        respond(401, """{"message":"Invalid JWT: publishable key cannot be used as Bearer"}""")
                    } else if (authHeader.contains("stale.user.jwt")) {
                        respond(401, """{"message":"Expired stale user JWT"}""")
                    } else {
                        respond(200, """{}""")
                    }
                }

                path == "/auth/v1/verify" -> {
                    if (apiKeyHeader != expectedKey()) {
                        respond(401, """{"message":"No API key found in request"}""")
                    } else {
                        respond(
                            200,
                            """{"access_token":"real-jwt-token","refresh_token":"refresh-123","user":{"id":"u1","email":"daniel@example.com"}}"""
                        )
                    }
                }

                else -> respond(404, """{"error":"Not found"}""")
            }
        }
        server.start()
    }

    @After
    fun tearDown() {
        server.stop(0)
    }

    private fun createService(userToken: String = ""): RealApiService {
        return RealApiService(
            baseUrl = "$baseHost/smooth-api/",
            supabaseUrl = baseHost,
            tokenProvider = { userToken },
            anonKeyProvider = { "" },
            publicKeyProvider = { "" }
        )
    }

    @Test
    fun signUp_fetchesAnonKeyFromSmoothApi_andTriggersOtpVerification() = runTest {
        val service = createService()
        val res = service.register("daniel@example.com", "secret123", "Daniel")
        assertTrue("Expected register success, got: ${res.exceptionOrNull()}", res.isSuccess)
        val auth = res.getOrThrow()
        assertTrue("Sign up without immediate session must require OTP", auth.requiresOtpVerification)
        assertTrue(recordedRequests.any { it.startsWith("POST /auth/v1/signup") })
        assertTrue("Supabase auth call must include discovered apikey", recordedApiKeys.contains("test-anon-key-123"))
    }

    @Test
    fun signUp_withEmptyIdentities_resendsConfirmationOtp() = runTest {
        signUpIdentitiesEmpty = true
        val service = createService()
        val res = service.register("daniel@example.com", "secret123", "Daniel")
        assertTrue(res.isSuccess)
        assertTrue(
            "Expected explicit /auth/v1/resend when Supabase returns empty identities",
            recordedRequests.any { it.startsWith("POST /auth/v1/resend") && it.contains("signup") }
        )
    }

    @Test
    fun signInWithEmailOtp_sendsOtpWithDiscoveredApiKey_andVerifies() = runTest {
        val service = createService()
        val otpRes = service.requestEmailOtpSignIn("daniel@example.com")
        assertTrue("Expected sendOtp success, got: ${otpRes.exceptionOrNull()}", otpRes.isSuccess)
        assertTrue(recordedRequests.any { it.startsWith("POST /auth/v1/otp") })

        val verifyRes = service.verifyOtp(OtpFlowMode.EMAIL_SIGN_IN, "daniel@example.com", "123456")
        assertTrue(verifyRes.isSuccess)
        assertEquals("real-jwt-token", verifyRes.getOrThrow().token)
    }

    @Test
    fun publishableKeyOnly_doesNotSendPublishableKeyInAuthorizationBearer() = runTest {
        publishableKeyOnly = true
        val service = createService()

        val otpRes = service.requestEmailOtpSignIn("daniel@example.com")
        assertTrue("Expected OTP send success with sb_publishable_ apikey, got: ${otpRes.exceptionOrNull()}", otpRes.isSuccess)
        assertTrue(recordedRequests.any { it.startsWith("POST /auth/v1/otp") })
        assertTrue(recordedApiKeys.contains("sb_publishable_only_abc"))
        assertFalse(
            "sb_publishable_ key must NEVER be placed in Authorization Bearer header",
            recordedAuthHeaders.any { it.contains("sb_publishable_") }
        )
    }

    @Test
    fun staleUserToken_isNotSentOnPublicOtpOrSignUpRequests() = runTest {
        val service = createService(userToken = "stale.user.jwt")

        val otpRes = service.requestEmailOtpSignIn("daniel@example.com")
        assertTrue("Expected OTP send to ignore stale token, got: ${otpRes.exceptionOrNull()}", otpRes.isSuccess)
        assertTrue(recordedRequests.any { it.startsWith("POST /auth/v1/otp") })
        assertFalse(
            "Stale user JWT must not be attached to /auth/v1/otp",
            recordedAuthHeaders.any { it.contains("POST /auth/v1/otp") && it.contains("stale.user.jwt") }
        )
    }

    @Test
    fun catchAllConfigJsonOnEdgePost_fallsBackToSupabaseOtpAndSignUp() = runTest {
        catchAllConfigOnEdgePost = true
        val service = createService()

        val otpRes = service.requestEmailOtpSignIn("daniel@example.com")
        assertTrue("Expected fallback to /auth/v1/otp when edge returns config JSON, got: ${otpRes.exceptionOrNull()}", otpRes.isSuccess)
        assertTrue(
            "Catch-all config JSON on smooth-api must still reach POST /auth/v1/otp",
            recordedRequests.any { it.startsWith("POST /auth/v1/otp") }
        )

        val regRes = service.register("daniel@example.com", "secret123", "Daniel")
        assertTrue("Expected fallback to /auth/v1/signup when edge returns config JSON, got: ${regRes.exceptionOrNull()}", regRes.isSuccess)
        assertTrue(
            "Catch-all config JSON on smooth-api must still reach POST /auth/v1/signup",
            recordedRequests.any { it.startsWith("POST /auth/v1/signup") }
        )
    }

    @Test
    fun smoothApiAuth_parsesErrorFalse_andOtpSentOnLoginAndSignUp() = runTest {
        edgeHandlesAuth = true
        val service = createService()

        val regRes = service.register("daniel@example.com", "secret123", "Daniel")
        assertTrue("Edge register failed: ${regRes.exceptionOrNull()}", regRes.isSuccess)
        assertTrue(regRes.getOrThrow().requiresOtpVerification)

        val loginRes = service.login("daniel@example.com", "secret123")
        assertTrue("Edge login with error:false failed: ${loginRes.exceptionOrNull()}", loginRes.isSuccess)
        assertTrue(loginRes.getOrThrow().requiresOtpVerification)
    }

    @Test
    fun edge400UnknownAction_continuesToActionAliasesAndOtpSucceeds() = runTest {
        edgeReturns400MissingAction = true
        val service = createService()
        val otpRes = service.requestEmailOtpSignIn("daniel@example.com")
        assertTrue("Expected action alias send-otp to succeed, got: ${otpRes.exceptionOrNull()}", otpRes.isSuccess)
        assertEquals("OTP sent via action", otpRes.getOrThrow())
    }

    @Test
    fun genericHealth200OnEdge_fallsBackToSupabaseOtp() = runTest {
        genericCatchAll200 = true
        val service = createService()
        val otpRes = service.requestEmailOtpSignIn("daniel@example.com")
        assertTrue("Expected fallback to /auth/v1/otp, got: ${otpRes.exceptionOrNull()}", otpRes.isSuccess)
        assertTrue(recordedRequests.any { it.startsWith("POST /auth/v1/otp") })
    }

    @Test
    fun signUp_withEmptyIdentities_surfacesResendCooldownErrorInsteadOfSwallowing() = runTest {
        signUpIdentitiesEmpty = true
        resendReturns422 = true
        val service = createService()
        val res = service.register("daniel@example.com", "secret123", "Daniel")
        assertTrue("Expected resend cooldown error to fail clearly", res.isFailure)
        assertTrue(res.exceptionOrNull()?.message.orEmpty().contains("60 seconds"))
    }

    @Test
    fun supabaseJsNullUserSessionOtpResponse_acceptedWithoutDuplicateAuthV1OtpCall() = runTest {
        supabaseJsOtpResult = true
        val service = createService()
        val otpRes = service.requestEmailOtpSignIn("daniel@example.com")
        assertTrue("Expected @supabase/supabase-js OTP response to succeed, got: ${otpRes.exceptionOrNull()}", otpRes.isSuccess)
        assertFalse(
            "Must NOT fire a duplicate POST /auth/v1/otp when smooth-api already returned {data:{user:null,session:null},error:null}",
            recordedRequests.any { it.startsWith("POST /auth/v1/otp") }
        )
    }

    @Test
    fun edgeCamelCaseSendOtpAction_succeedsWithoutRateLimitFallback() = runTest {
        edgeReturnsCamelCaseSendOtp = true
        val service = createService()
        val otpRes = service.requestEmailOtpSignIn("daniel@example.com")
        assertTrue("Expected camelCase action=sendOtp to succeed, got: ${otpRes.exceptionOrNull()}", otpRes.isSuccess)
        assertFalse(
            "Must NOT hit /auth/v1/otp after smooth-api action=sendOtp succeeded",
            recordedRequests.any { it.startsWith("POST /auth/v1/otp") }
        )
    }

    @Test
    fun githubAuthUrl_doesNotCallSmoothApi() = runTest {
        val service = createService()
        val urlRes = service.getGitHubAuthUrl()
        assertTrue(urlRes.isSuccess)
        val url = urlRes.getOrThrow()
        assertTrue(url.contains("/auth/v1/authorize"))
        assertTrue(url.contains("provider=github"))
        assertTrue(url.contains("code_challenge="))
        assertFalse(
            "GitHub OAuth URL must not call smooth-api GitHub endpoints",
            recordedRequests.any { it.contains("/smooth-api/auth/github") || it.contains("/smooth-api/github") }
        )
    }
}
