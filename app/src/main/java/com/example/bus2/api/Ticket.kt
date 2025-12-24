package com.example.bus2.api

data class Ticket(
    val ticketId: Int,
    val userId: Int,
    val departure: String,
    val destination: String,
    val tripDate: String,
    val tickets: Int? = null // Поле не возвращается в текущем запросе, но оставлено для совместимости
)