package com.example.bus2.api

import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

data class EventTicket(
    val ticketId: Int,
    val eventId: Int,
    val eventTitle: String,
    val eventCategory: String,
    val venue: String,
    val eventDate: String,        // Дата в формате "yyyy-MM-dd"
    val eventTime: String = "19:00", // Время в формате "HH:mm"
    val quantity: Int,
    val totalPrice: Double,
    val purchaseDate: String,
    val bonusUsed: Int = 0,
    val seats: List<String> = emptyList()
) {
    // Метод для получения полной даты и времени
    fun getFullDateTime(): String {
        return "$eventDate $eventTime"
    }

    // Метод для проверки, активен ли билет (мероприятие еще не прошло + 3 часа после)
    fun isActive(): Boolean {
        return !isEventPassed()
    }

    // Метод для проверки, прошло ли мероприятие (текущее время > время мероприятия + 3 часа)
    fun isEventPassed(): Boolean {
        return try {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            val eventDateTime = dateFormat.parse("$eventDate $eventTime")

            // Добавляем 3 часа к времени мероприятия
            val calendar = Calendar.getInstance()
            calendar.time = eventDateTime ?: Date()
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
            val eventDateTime = dateFormat.parse("$eventDate $eventTime") ?: return false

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

    // Метод для получения времени до мероприятия в миллисекундах
    fun getTimeUntilEvent(): Long {
        return try {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            val eventDateTime = dateFormat.parse("$eventDate $eventTime")
            val currentTime = Date()
            (eventDateTime?.time ?: 0L) - currentTime.time
        } catch (e: Exception) {
            0L
        }
    }

    // Метод для получения времени до окончания мероприятия (+3 часа) в миллисекундах
    fun getTimeUntilEventEnd(): Long {
        return try {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            val eventDateTime = dateFormat.parse("$eventDate $eventTime") ?: return 0L

            val calendar = Calendar.getInstance()
            calendar.time = eventDateTime
            calendar.add(Calendar.HOUR_OF_DAY, 3) // +3 часа после начала
            val eventEndTime = calendar.time

            val currentTime = Date()
            eventEndTime.time - currentTime.time
        } catch (e: Exception) {
            0L
        }
    }

    // СОВМЕСТИМОСТЬ: Метод для использования в NotificationManager
    fun getTimeUntilEventForNotifications(): Long {
        return getTimeUntilEvent()
    }

    // СОВМЕСТИМОСТЬ: Метод для использования в адаптерах
    fun isPastEvent(): Boolean {
        return isEventPassed()
    }
}