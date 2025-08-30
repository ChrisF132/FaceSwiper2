package com.example.cameraxpractice

import com.example.cameraxpractice.models.*
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    @GET("/health")
    suspend fun healthCheck(): Response<Unit>

    @POST("/users/google-signin")
    suspend fun googleSignIn(@Body request: GoogleSignInRequest): Response<User>

    @POST("/users")
    suspend fun registerUser(@Body user: User): Response<ApiResponse<User>>

    @GET("/users/{id}")
    suspend fun getUser(@Path("id") id: String): Response<ApiResponse<User>>

    @POST("/users/send-verification-email")
    suspend fun sendVerificationEmail(@Body request: SendVerificationEmailRequest): Response<ApiResponse<Unit>>

    @POST("/users/verify-email")
    suspend fun verifyEmail(@Body request: EmailVerificationRequest): Response<ApiResponse<Unit>>

    @POST("/users/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("/auth/validate-token")
    suspend fun validateToken(@Header("Authorization") token: String): Response<ApiResponse<Unit>>

    @POST("/auth/refresh-token")
    suspend fun refreshToken(@Header("Authorization") refreshToken: String): Response<ApiResponse<Session>>
}