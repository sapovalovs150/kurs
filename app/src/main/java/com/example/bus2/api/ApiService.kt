package com.example.bus2.api

import retrofit2.Call
import retrofit2.http.*

interface ApiService {
    // Аутентификация
    @POST("auth/register")
    fun register(@Body request: RegisterRequest): Call<RegisterResponse>

    @POST("auth/login")
    fun login(@Body request: LoginRequest): Call<LoginResponse>

    // РАСШИРЕННАЯ АВТОРИЗАЦИЯ
    @POST("auth/forgot-password")
    fun forgotPassword(@Body request: ForgotPasswordRequest): Call<BaseResponse>

    @POST("auth/reset-password")
    fun resetPassword(@Body request: ResetPasswordRequest): Call<BaseResponse>

    @POST("auth/change-password")
    fun changePassword(@Body request: ChangePasswordRequest): Call<BaseResponse>

    @POST("auth/verify-email")
    fun verifyEmail(@Body request: VerifyEmailRequest): Call<BaseResponse>

    @POST("auth/logout")
    fun logout(@Body request: LogoutRequest): Call<BaseResponse>

    @GET("users/profile")
    fun getCurrentUserProfile(): Call<UserProfileResponse>

    // СОБЫТИЯ
    @POST("events/register")
    fun registerForEvent(@Body request: EventRegisterRequest): Call<RegisterResponse>

    @GET("events/search")
    fun searchEvents(
        @Query("category") category: String?,
        @Query("venue") venue: String?,
        @Query("eventDate") eventDate: String?
    ): Call<List<Event>>

    @GET("events/tickets")
    fun getEventTickets(@Query("userId") userId: Int): Call<List<EventTicket>>

    @DELETE("events/tickets/{ticketId}")
    fun cancelEventRegistration(@Path("ticketId") ticketId: Int): Call<CancelResponse>

    @GET("users/{userId}")
    fun getUserProfile(@Path("userId") userId: Int): Call<UserProfileResponse>
}