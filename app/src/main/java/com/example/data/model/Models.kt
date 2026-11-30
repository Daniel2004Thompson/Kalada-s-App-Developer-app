package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

enum class FrameworkType(
    val apiValue: String,
    val displayName: String,
    val subtitle: String,
    val templateName: String
) {
    @Json(name = "kotlin")
    KOTLIN(
        apiValue = "kotlin",
        displayName = "Kotlin · Jetpack Compose",
        subtitle = "Native Android · Material 3 · Gradle KTS",
        templateName = "kotlin-template"
    ),
    @Json(name = "flutter")
    FLUTTER(
        apiValue = "flutter",
        displayName = "Flutter · Dart 3",
        subtitle = "Cross-ready Android · Material 3 · Web Preview",
        templateName = "flutter-template"
    )
}

enum class StarterTemplate(
    val apiValue: String,
    val title: String,
    val description: String,
    val defaultPrompt: String
) {
    NONE(
        apiValue = "blank",
        title = "Custom Idea",
        description = "Start from your own plain-language description",
        defaultPrompt = ""
    ),
    STORE(
        apiValue = "store",
        title = "Storefront",
        description = "Product catalog, search, cart, and order summary",
        defaultPrompt = "Build a sleek mobile storefront app with featured product cards, category filter chips, search bar, shopping cart drawer, and checkout summary."
    ),
    CHAT(
        apiValue = "chat",
        title = "Team Chat",
        description = "Channels, message threads, and live typing status",
        defaultPrompt = "Create a clean team messaging app with channel list, unread counters, message bubbles with timestamps, and a quick-reply composer."
    ),
    BILL_PAYMENT(
        apiValue = "bill_payment",
        title = "Bill Payment",
        description = "Utilities, upcoming due dates, and payment receipts",
        defaultPrompt = "Build a bill payment tracker app with upcoming utility bills, one-tap pay confirmation dialog, category breakdown, and downloadable receipt history."
    ),
    NOTES(
        apiValue = "notes",
        title = "Smart Notes",
        description = "Pinned checklists, tags, and instant search",
        defaultPrompt = "Build a fast offline-ready notes and checklist app with color-coded tags, pinned notes section, search bar, and a floating button to add notes."
    )
}

enum class GenerationStage(val label: String, val stepIndex: Int) {
    @Json(name = "queued")
    QUEUED("Queued", 0),
    @Json(name = "generating")
    GENERATING("Generating", 1),
    @Json(name = "validating")
    VALIDATING("Validating", 2),
    @Json(name = "pushing_github")
    PUSHING_GITHUB("Pushing to GitHub", 3),
    @Json(name = "building")
    BUILDING("Building", 4),
    @Json(name = "fixing")
    FIXING("Auto-Fixing Build", 4),
    @Json(name = "done")
    DONE("Done", 5),
    @Json(name = "failed")
    FAILED("Failed", 5)
}

enum class BuildType(val apiValue: String, val label: String) {
    @Json(name = "debug_preview")
    DEBUG_PREVIEW("debug_preview", "Debug & Previews"),
    @Json(name = "release_apk")
    RELEASE_APK("release_apk", "Release APK")
}

enum class BuildStatus(val label: String) {
    @Json(name = "queued")
    QUEUED("Queued"),
    @Json(name = "in_progress")
    IN_PROGRESS("Running"),
    @Json(name = "fixing")
    FIXING("AI Auto-Fix"),
    @Json(name = "succeeded")
    SUCCEEDED("Succeeded"),
    @Json(name = "failed")
    FAILED("Failed")
}

enum class UserPlan(val displayName: String, val dailyEmulatorMinutes: Int) {
    @Json(name = "free")
    FREE("Free Starter", 0),
    @Json(name = "pro")
    PRO("Pro Builder", 30)
}

enum class OtpFlowMode(val supabaseType: String, val label: String) {
    SIGNUP("signup", "Verify Sign Up OTP"),
    EMAIL_SIGN_IN("email", "Sign In with OTP"),
    PASSWORD_RESET("recovery", "Reset Password with OTP"),
    EMAIL_CHANGE("email_change", "Verify New Email OTP")
}

@JsonClass(generateAdapter = true)
data class SupabaseConfigResponse(
    @Json(name = "supabase_url") val supabaseUrl: String? = null,
    @Json(name = "edge_function_url") val edgeFunctionUrl: String? = null,
    @Json(name = "anon_key") val anonKey: String? = null,
    @Json(name = "public_key") val publicKey: String? = null,
    @Json(name = "publishable_key") val publishableKey: String? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseSignUpRequest(
    val email: String,
    val password: String,
    val data: Map<String, String>? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseSignInRequest(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class SupabaseOtpRequest(
    val email: String,
    @Json(name = "create_user") val createUser: Boolean = true
)

@JsonClass(generateAdapter = true)
data class SupabaseRecoverRequest(
    val email: String
)

@JsonClass(generateAdapter = true)
data class SupabaseResendRequest(
    val type: String,
    val email: String
)

@JsonClass(generateAdapter = true)
data class SupabaseVerifyOtpRequest(
    val type: String,
    val email: String,
    val token: String
)

@JsonClass(generateAdapter = true)
data class SupabaseUpdateUserRequest(
    val email: String? = null,
    val password: String? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseUserDto(
    val id: String = "",
    val email: String? = null,
    @Json(name = "new_email") val newEmail: String? = null,
    @Json(name = "email_confirmed_at") val emailConfirmedAt: String? = null,
    @Json(name = "user_metadata") val userMetadata: Map<String, Any?>? = null,
    val identities: List<Map<String, Any?>>? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthResponse(
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    @Json(name = "token_type") val tokenType: String? = null,
    val user: SupabaseUserDto? = null,
    // In some Supabase signup responses when email confirmation is required, user fields sit at root
    val id: String? = null,
    val email: String? = null,
    val identities: List<Map<String, Any?>>? = null
)

@JsonClass(generateAdapter = true)
data class UserProfile(
    val id: String,
    val email: String,
    val displayName: String,
    val plan: UserPlan = UserPlan.FREE,
    val creditsBalance: Int = 50
)

@JsonClass(generateAdapter = true)
data class GitHubConnection(
    val connected: Boolean,
    val username: String? = null,
    val avatarUrl: String? = null,
    val scopeNote: String = "repo, workflow (create repos, push code, read Actions runs)"
)

@JsonClass(generateAdapter = true)
data class AuthRequest(
    val email: String,
    val password: String,
    val displayName: String? = null
)

@JsonClass(generateAdapter = true)
data class AuthResponse(
    val token: String,
    val refreshToken: String? = null,
    val requiresOtpVerification: Boolean = false,
    val statusMessage: String? = null,
    val user: UserProfile,
    val github: GitHubConnection
)

@JsonClass(generateAdapter = true)
data class CreateProjectRequest(
    val name: String,
    val description: String,
    val framework: FrameworkType,
    val starterTemplate: StarterTemplate = StarterTemplate.NONE,
    val isPrivateRepo: Boolean = true
)

@JsonClass(generateAdapter = true)
data class EditProjectRequest(
    val instruction: String
)

@JsonClass(generateAdapter = true)
data class TriggerBuildRequest(
    val buildType: BuildType
)

@JsonClass(generateAdapter = true)
data class ProjectFile(
    val path: String,
    val content: String,
    val version: Int = 1,
    val isReadOnly: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ChatEditMessage(
    val id: String,
    val sender: String,
    val message: String,
    val timestampLabel: String,
    val affectedFiles: List<String> = emptyList(),
    val commitSha: String? = null
)

@JsonClass(generateAdapter = true)
data class ScreenshotPreview(
    val id: String,
    val screenTitle: String,
    val imageUrl: String? = null,
    val toolUsed: String = "Paparazzi"
)

@JsonClass(generateAdapter = true)
data class PreviewBundle(
    val screenshots: List<ScreenshotPreview> = emptyList(),
    val webPreviewUrl: String? = null,
    val webPreviewHtml: String? = null,
    val emulatorStreamUrl: String? = null,
    val emulatorAppetizePublicKey: String? = null,
    val emulatorSessionCapMinutes: Int = 5,
    val emulatorRemainingMinutesToday: Int = 18,
    val previewRetentionDays: Int = 7
)

@JsonClass(generateAdapter = true)
data class BuildRun(
    val id: String,
    val runId: Long,
    val buildType: BuildType,
    val status: BuildStatus,
    val attemptNumber: Int = 1,
    val maxAttempts: Int = 3,
    val commitSha: String,
    val startedAtLabel: String,
    val durationLabel: String,
    val apkUrl: String? = null,
    val apkSizeMb: String? = null,
    val logExcerpt: String
)

@JsonClass(generateAdapter = true)
data class ProjectSummary(
    val id: String,
    val appName: String,
    val packageId: String,
    val summary: String,
    val framework: FrameworkType,
    val stage: GenerationStage,
    val latestBuildStatus: BuildStatus,
    val isPrivateRepo: Boolean,
    val repoUrl: String? = null,
    val updatedAtLabel: String,
    val hasReleaseApk: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ProjectDetail(
    val id: String,
    val appName: String,
    val packageId: String,
    val prompt: String,
    val summary: String,
    val plainLanguageHighlights: List<String>,
    val framework: FrameworkType,
    val stage: GenerationStage,
    val stageDetailMessage: String,
    val fixAttempt: Int = 0,
    val maxFixAttempts: Int = 3,
    val isPrivateRepo: Boolean,
    val repoUrl: String? = null,
    val latestCommitSha: String,
    val version: Int,
    val files: List<ProjectFile>,
    val chatHistory: List<ChatEditMessage>,
    val previews: PreviewBundle,
    val builds: List<BuildRun>,
    val releaseConfirmed: Boolean = false,
    val updatedAtLabel: String
)

@JsonClass(generateAdapter = true)
data class CreditLedgerEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val deltaCredits: Int,
    val timestampLabel: String
)

@JsonClass(generateAdapter = true)
data class CreditsOverview(
    val balance: Int,
    val plan: UserPlan,
    val freeMonthlyAllowance: Int,
    val emulatorMinutesUsedToday: Int,
    val emulatorMinutesLimitToday: Int,
    val ledger: List<CreditLedgerEntry>
)

@JsonClass(generateAdapter = true)
data class ExportZipResult(
    val fileName: String,
    val downloadUrl: String? = null,
    val files: List<ProjectFile> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GitHubAuthUrlResponse(
    val authUrl: String
)
