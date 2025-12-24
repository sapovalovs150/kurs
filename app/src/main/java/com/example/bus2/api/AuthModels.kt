package com.example.bus2.api

// ОСНОВНЫЕ МОДЕЛИ АУТЕНТИФИКАЦИИ
data class LoginRequest(
    val login: String,
    val password: String
)

data class LoginResponse(
    val success: Boolean,
    val message: String,
    val userId: Int,
    val userName: String,
    val token: String?
)

data class CancelResponse(
    val success: Boolean,
    val message: String
)

data class RegisterRequest(
    val fullName: String,
    val email: String,
    val phone: String,
    val login: String,
    val password: String
)

data class RegisterResponse(
    val success: Boolean,
    val message: String,
    val userId: Int
)

data class UserProfileResponse(
    val fullName: String?,
    val email: String?,
    val phone: String?
)

// БАЗОВЫЙ ОТВЕТ
data class BaseResponse(
    val success: Boolean,
    val message: String
)

// РАСШИРЕННЫЕ МОДЕЛИ АУТЕНТИФИКАЦИИ
data class ForgotPasswordRequest(
    val email: String
)

data class ResetPasswordRequest(
    val token: String,
    val newPassword: String
)

data class ChangePasswordRequest(
    val currentPassword: String,
    val newPassword: String
)

data class VerifyEmailRequest(
    val token: String
)

data class LogoutRequest(
    val userId: Int
)

// МОДЕЛИ ДЛЯ МЕРОПРИЯТИЙ
data class EventRegisterRequest(
    val userId: Int,
    val eventId: Int,
    val seats: List<String>
)