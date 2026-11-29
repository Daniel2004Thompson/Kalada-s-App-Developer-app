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
import retrofit2.http.Body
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
    suspend fun sendOtp(@Body request: SupabaseOtpRequest): Map<String, Any?>

    @POST("recover")
    suspend fun recoverPassword(@Body request: SupabaseRecoverRequest): Map<String, Any?>

    @POST("resend")
    suspend fun resendOtp(@Body request: SupabaseResendRequest): Map<String, Any?>

    @POST("verify")
    suspend fun verifyOtp(@Body request: SupabaseVerifyOtpRequest): SupabaseAuthResponse

    @PUT("user")
    suspend fun updateUser(@Body request: SupabaseUpdateUserRequest): SupabaseUserDto

    @POST("logout")
    suspend fun logout()
}
