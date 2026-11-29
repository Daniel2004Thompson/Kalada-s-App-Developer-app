package com.example.data.api

import com.example.data.model.AuthRequest
import com.example.data.model.AuthResponse
import com.example.data.model.BuildRun
import com.example.data.model.CreateProjectRequest
import com.example.data.model.CreditsOverview
import com.example.data.model.EditProjectRequest
import com.example.data.model.ExportZipResult
import com.example.data.model.GitHubAuthUrlResponse
import com.example.data.model.GitHubConnection
import com.example.data.model.ProjectDetail
import com.example.data.model.ProjectSummary
import com.example.data.model.SupabaseConfigResponse
import com.example.data.model.TriggerBuildRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface KaladaRetrofitApi {
    @GET("config")
    suspend fun getProjectConfig(): SupabaseConfigResponse

    @POST("auth/register")
    suspend fun register(@Body request: AuthRequest): AuthResponse

    @POST("auth/login")
    suspend fun login(@Body request: AuthRequest): AuthResponse

    @GET("auth/github/url")
    suspend fun getGitHubAuthUrl(): GitHubAuthUrlResponse

    @GET("auth/github/callback")
    suspend fun completeGitHubCallback(
        @Query("code") code: String?,
        @Query("username") username: String?
    ): GitHubConnection

    @POST("auth/github/disconnect")
    suspend fun disconnectGitHub(): GitHubConnection

    @GET("auth/github/status")
    suspend fun getGitHubStatus(): GitHubConnection

    @GET("projects")
    suspend fun getProjects(): List<ProjectSummary>

    @POST("projects")
    suspend fun createProject(@Body request: CreateProjectRequest): ProjectDetail

    @GET("projects/{id}")
    suspend fun getProject(@Path("id") projectId: String): ProjectDetail

    @POST("projects/{id}/edit")
    suspend fun editProjectByChat(
        @Path("id") projectId: String,
        @Body request: EditProjectRequest
    ): ProjectDetail

    @GET("projects/{id}/builds")
    suspend fun getProjectBuilds(@Path("id") projectId: String): List<BuildRun>

    @POST("projects/{id}/builds")
    suspend fun triggerBuild(
        @Path("id") projectId: String,
        @Body request: TriggerBuildRequest
    ): BuildRun

    @GET("projects/{id}/zip")
    suspend fun exportProjectZip(@Path("id") projectId: String): ExportZipResult

    @GET("credits")
    suspend fun getCreditsOverview(): CreditsOverview
}
