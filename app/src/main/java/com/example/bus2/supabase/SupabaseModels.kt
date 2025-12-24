package com.example.bus2.api

import java.text.SimpleDateFormat
import java.util.*

// 🔥 МОДЕЛИ ДЛЯ SUPABASE
data class SupabaseEvent(
    val id: Int,
    val title: String,
    val description: String?,
    val category: String,
    val venue: String,
    val event_date: String,
    val event_time: String,
    val total_seats: Int,
    val available_seats: Int,
    val price: Double,
    val image_url: String?,
    val created_at: String?
) {
    fun toEvent(): Event {
        return Event(
            eventId = id,
            title = title,
            category = category,
            venue = venue,
            eventDate = event_date,
            eventTime = event_time,
            availableTickets = available_seats,
            price = price,
            description = description
        )
    }
}

// Классы для ответов от Supabase
data class SupabaseListResponse<T>(
    val data: List<T> = emptyList(),
    val error: String? = null
)

data class SupabaseSingleResponse<T>(
    val data: T? = null,
    val error: String? = null
)