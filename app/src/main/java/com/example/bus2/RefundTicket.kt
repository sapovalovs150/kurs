package com.example.bus2.api

data class RefundTicket(
    val originalTicketId: Int,
    val eventTitle: String,
    val eventDate: String,
    val eventTime: String = "19:00", // ДОБАВЛЕНО: время мероприятия
    val refundAmount: Double,
    val refundDate: Long, // timestamp
    val seats: List<String> = emptyList()
)