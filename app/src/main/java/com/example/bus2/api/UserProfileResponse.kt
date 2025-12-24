package com.example.bus2.api

// РАСШИРЕННАЯ МОДЕЛЬ ПРОФИЛЯ (для отображения в UI)
data class ExtendedUserProfileResponse(
    val fullName: String,
    val email: String,
    val phone: String,
    val birthDate: String?, // Может быть null
    val ticketCount: Int,
    val lastTrip: String?, // Может быть null
    val bonusPoints: Int = 0
)