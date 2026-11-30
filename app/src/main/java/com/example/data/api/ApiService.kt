package com.example.data.api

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

interface ApiService {
    suspend fun fetchProjectConfig(): Result<SupabaseConfigResponse>
    suspend fun register(email: String, password: String, displayName: String): Result<AuthResponse>
    suspend fun login(email: String, password: String): Result<AuthResponse>
    suspend fun requestEmailOtpSignIn(email: String): Result<String>
    suspend fun requestPasswordResetOtp(email: String): Result<String>
    suspend fun resendOtp(mode: OtpFlowMode, email: String): Result<String>
    suspend fun verifyOtp(
        mode: OtpFlowMode,
        email: String,
        otpCode: String,
        newPassword: String? = null
    ): Result<AuthResponse>
    suspend fun requestEmailChangeOtp(newEmail: String): Result<String>
    suspend fun confirmEmailChangeOtp(newEmail: String, otpCode: String): Result<String>
    suspend fun updatePassword(newPassword: String): Result<String>
    suspend fun signOutRemote(): Result<Unit>

    suspend fun getGitHubAuthUrl(): Result<String>
    suspend fun completeGitHubCallback(
        code: String? = null,
        username: String? = null,
        accessToken: String? = null,
        refreshToken: String? = null,
        providerToken: String? = null
    ): Result<GitHubConnection>
    suspend fun disconnectGitHub(): Result<GitHubConnection>
    suspend fun getGitHubStatus(): Result<GitHubConnection>
    suspend fun getProjects(): Result<List<ProjectSummary>>
    suspend fun createProject(request: CreateProjectRequest): Result<ProjectDetail>
    suspend fun getProject(projectId: String): Result<ProjectDetail>
    suspend fun editProjectByChat(projectId: String, instruction: String): Result<ProjectDetail>
    suspend fun getProjectBuilds(projectId: String): Result<List<BuildRun>>
    suspend fun triggerBuild(projectId: String, buildType: BuildType): Result<BuildRun>
    suspend fun exportProjectZip(projectId: String): Result<ExportZipResult>
    suspend fun getCreditsOverview(): Result<CreditsOverview>
    suspend fun switchPlan(plan: UserPlan): Result<CreditsOverview>
}
