package com.example.bus2.api

import java.text.SimpleDateFormat
import java.util.*

data class Event(
    val eventId: Int,
    val title: String,
    val category: String,
    val venue: String,
    val eventDate: String,        // Дата в формате "yyyy-MM-dd"
    val eventTime: String = "19:00", // Время в формате "HH:mm"
    val availableTickets: Int,
    val price: Double,
    val description: String? = null,
    val organizer: String? = null
) {
    // Метод для получения полной даты и времени
    fun getFullDateTime(): String {
        return "$eventDate $eventTime"
    }

    // Метод для проверки, прошло ли мероприятие (текущее время > время мероприятия + 3 часа)
    fun isEventPassed(): Boolean {
        return try {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            val eventDateTime = dateFormat.parse("$eventDate $eventTime")

            // Добавляем 3 часа к времени мероприятия
            val calendar = Calendar.getInstance()
            calendar.time = eventDateTime
            calendar.add(Calendar.HOUR_OF_DAY, 3) // +3 часа после начала
            val eventEndTime = calendar.time

            val currentTime = Date()
            currentTime.after(eventEndTime) // Текущее время после окончания мероприятия (+3 часа)
        } catch (e: Exception) {
            false
        }
    }

    // Метод для проверки, идет ли мероприятие сейчас (в течение 3 часов после начала)
    fun isEventOngoing(): Boolean {
        return try {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            val eventDateTime = dateFormat.parse("$eventDate $eventTime")

            val currentTime = Date()
            val threeHoursAfter = Calendar.getInstance().apply {
                time = eventDateTime
                add(Calendar.HOUR_OF_DAY, 3)
            }.time

            // Мероприятие идет, если текущее время между началом и +3 часами
            currentTime.after(eventDateTime) && currentTime.before(threeHoursAfter)
        } catch (e: Exception) {
            false
        }
    }

    // Метод для проверки, доступно ли мероприятие для покупки (еще не началось)
    fun isAvailableForBooking(): Boolean {
        return try {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            val eventDateTime = dateFormat.parse("$eventDate $eventTime")
            val currentTime = Date()
            currentTime.before(eventDateTime) // Текущее время до начала мероприятия
        } catch (e: Exception) {
            false
        }
    }

    // Метод для получения времени до мероприятия в миллисекундах
    fun getTimeUntilEvent(): Long {
        return try {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            val eventDateTime = dateFormat.parse("$eventDate $eventTime")
            val currentTime = Date()
            eventDateTime?.time?.minus(currentTime.time) ?: 0L
        } catch (e: Exception) {
            0L
        }
    }
}