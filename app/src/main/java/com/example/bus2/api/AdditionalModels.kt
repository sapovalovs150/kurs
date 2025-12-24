package com.example.bus2.api

data class EventCategory(
    val id: Int,
    val name: String // "Концерт", "Театр", "Кино", "Спорт" и т.д.
)

data class Venue(
    val id: Int,
    val name: String,
    val address: String,
    val capacity: Int
)

data class Seat(
    val id: Int,
    val row: String,
    val number: Int,
    val type: String, // "STANDARD", "VIP", "PREMIUM"
    val price: Double
)

data class BookRequest(
    val userId: Int,
    val tripId: Int,
    val passengers: Int
)

data class BookResponse(
    val success: Boolean,
    val message: String,
    val ticketId: Int
)

// 🔥 ОБНОВЛЕНО: Добавлено поле bonus_points
data class ProfileResponse(
    val id: String,
    val full_name: String?,
    val phone: String?,
    val birth_date: String?,
    val gender: String?,
    val created_at: String,
    val updated_at: String,
    val bonus_points: Int? = 0 // 🔥 ДОБАВЛЕНО - бонусные баллы
)

// 🔥 ОБНОВЛЕНО: Добавлено поле bonus_points
data class ProfileRequest(
    val id: String,
    val full_name: String? = null,
    val phone: String? = null,
    val birth_date: String? = null,
    val gender: String? = null,
    val bonus_points: Int? = 0 // 🔥 ДОБАВЛЕНО
)

data class BonusUpdateRequest(
    val bonus_points: Int
)

// 🔥 МОДЕЛИ ДЛЯ ИЗБРАННОГО
data class FavoriteResponse(
    val id: Int,
    val user_id: String,  // 🔥 ВАЖНО: user_id (с подчеркиванием)
    val event_id: Int,    // 🔥 ВАЖНО: event_id (с подчеркиванием)
    val created_at: String? = null
)

data class Favorite(
    val id: Int? = null,
    val user_id: String,
    val event_id: Int,
    val created_at: String? = null
)

// Модель для запроса добавления в избранное
data class FavoriteRequest(
    val user_id: String,
    val event_id: Int
)

data class FavoriteCreateRequest(
    val user_id: String,
    val event_id: Int
)

// 🔥 МОДЕЛИ ДЛЯ БИЛЕТОВ
data class TicketResponse(
    val id: Int,
    val user_id: String,
    val event_id: Int,
    val event_title: String,
    val event_date: String,
    val event_time: String,
    val venue: String,
    val seats: List<String>,
    val quantity: Int,
    val total_price: Double,
    val purchase_date: String,
    val created_at: String? = null
)

data class TicketCreateRequest(
    val user_id: String,
    val event_id: Int,
    val event_title: String,
    val event_date: String,
    val event_time: String,
    val venue: String,
    val seats: List<String>,
    val quantity: Int,
    val total_price: Double,
    val purchase_date: String
)

// 🔥 МОДЕЛЬ ДЛЯ ОБНОВЛЕНИЯ ПРОФИЛЯ
data class ProfileUpdateRequest(
    val full_name: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val bonus_points: Int? = null
)