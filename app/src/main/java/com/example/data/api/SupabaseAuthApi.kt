package com.example.data.api

import com.example.data.model.SupabaseAuthResponse
import com.example.data.model.SupabaseOtpRequest
import com.example.data.model.SupabaseRecoverRequest
import com.example.data.model.SupabaseResendRequest
import com.example.data.model.SupabaseSignInRequest
import com.example.data.model.SupabaseSignUpRequest
import com.example.data.model.SupabaseUpdateUserRequest
import com.example.data.model.SupabaseUserDto
import com.example.data.model.SupabaseVerifyOtpRequest
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query

interface SupabaseAuthApi {
    @POST("signup")
    suspend fun signUp(@Body request: SupabaseSignUpRequest): SupabaseAuthResponse

    @POST("token")
    suspend fun signInWithPassword(
        @Query("grant_type") grantType: String = "password",
        @Body request: SupabaseSignInRequest
    ): SupabaseAuthResponse

    @POST("otp")
    suspend fun sendOtp(@Body request: SupabaseOtpRequest): Response<ResponseBody>

    @POST("recover")
    suspend fun recoverPassword(@Body request: SupabaseRecoverRequest): Response<ResponseBody>

    @POST("resend")
    suspend fun resendOtp(@Body request: SupabaseResendRequest): Response<ResponseBody>

    @POST("verify")
    suspend fun verifyOtp(@Body request: SupabaseVerifyOtpRequest): SupabaseAuthResponse

    @GET("user")
    suspend fun getUser(): SupabaseUserDto

    @PUT("user")
    suspend fun updateUser(@Body request: SupabaseUpdateUserRequest): SupabaseUserDto

    @POST("logout")
    suspend fun logout(): Response<ResponseBody>
}
