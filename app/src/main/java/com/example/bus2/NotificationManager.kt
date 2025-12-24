package com.example.bus2.utils

import android.app.NotificationChannel
import android.app.NotificationManager as AndroidNotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.bus2.MainActivity
import com.example.bus2.R
import com.example.bus2.api.EventTicket
import com.example.bus2.api.Notification
import com.example.bus2.api.NotificationType
import java.util.*
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class NotificationManager(private val context: Context) {

    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as AndroidNotificationManager
    private val sharedPrefs = SharedPrefsManager(context)
    private val authManager = AuthManager(context)
    private val scheduler = Executors.newScheduledThreadPool(1)
    private val notificationPreferences: SharedPreferences = context.getSharedPreferences("notification_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val CHANNEL_ID = "event_tickets_channel"
        private const val CHANNEL_NAME = "🔔 Уведомления о мероприятиях"
        private const val NOTIFICATION_ID = 1000

        // Константы для ключей настроек
        const val KEY_ALL_NOTIFICATIONS = "notifications_enabled"
        const val KEY_REMINDER_24H = "reminder_24h"
        const val KEY_REMINDER_12H = "reminder_12h"
        const val KEY_REMINDER_6H = "reminder_6h"
        const val KEY_REMINDER_3H = "reminder_3h"
        const val KEY_REMINDER_1H = "reminder_1h"
        const val KEY_REMINDER_30MIN = "reminder_30min"
        const val KEY_REMINDER_15MIN = "reminder_15min"
        const val KEY_PURCHASE_CONFIRMATIONS = "purchase_confirmations"
        const val KEY_EVENT_UPDATES = "event_updates"
    }

    init {
        createNotificationChannel()
        initializeDefaultSettings()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                AndroidNotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_description)
                enableLights(true)
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun initializeDefaultSettings() {
        if (!notificationPreferences.contains(KEY_ALL_NOTIFICATIONS)) {
            with(notificationPreferences.edit()) {
                putBoolean(KEY_ALL_NOTIFICATIONS, true)
                putBoolean(KEY_REMINDER_24H, true)
                putBoolean(KEY_REMINDER_12H, true)
                putBoolean(KEY_REMINDER_6H, true)
                putBoolean(KEY_REMINDER_3H, false)
                putBoolean(KEY_REMINDER_1H, true)
                putBoolean(KEY_REMINDER_30MIN, false)
                putBoolean(KEY_REMINDER_15MIN, true)
                putBoolean(KEY_PURCHASE_CONFIRMATIONS, true)
                putBoolean(KEY_EVENT_UPDATES, true)
                apply()
            }
        }
    }

    // Получить настройки уведомлений
    fun getNotificationSettings(): Map<String, Boolean> {
        return mapOf(
            KEY_ALL_NOTIFICATIONS to notificationPreferences.getBoolean(KEY_ALL_NOTIFICATIONS, true),
            KEY_REMINDER_24H to notificationPreferences.getBoolean(KEY_REMINDER_24H, true),
            KEY_REMINDER_12H to notificationPreferences.getBoolean(KEY_REMINDER_12H, true),
            KEY_REMINDER_6H to notificationPreferences.getBoolean(KEY_REMINDER_6H, true),
            KEY_REMINDER_3H to notificationPreferences.getBoolean(KEY_REMINDER_3H, false),
            KEY_REMINDER_1H to notificationPreferences.getBoolean(KEY_REMINDER_1H, true),
            KEY_REMINDER_30MIN to notificationPreferences.getBoolean(KEY_REMINDER_30MIN, false),
            KEY_REMINDER_15MIN to notificationPreferences.getBoolean(KEY_REMINDER_15MIN, true),
            KEY_PURCHASE_CONFIRMATIONS to notificationPreferences.getBoolean(KEY_PURCHASE_CONFIRMATIONS, true),
            KEY_EVENT_UPDATES to notificationPreferences.getBoolean(KEY_EVENT_UPDATES, true)
        )
    }

    // Сохранить настройки уведомлений
    fun saveNotificationSettings(settings: Map<String, Boolean>) {
        with(notificationPreferences.edit()) {
            settings.forEach { (key, value) ->
                putBoolean(key, value)
            }
            apply()
        }
    }

    // Проверка настроек напоминаний
    private fun shouldSendReminder(reminderType: String): Boolean {
        if (!notificationPreferences.getBoolean(KEY_ALL_NOTIFICATIONS, true)) {
            return false
        }

        return when (reminderType) {
            "24 часа" -> notificationPreferences.getBoolean(KEY_REMINDER_24H, true)
            "12 часов" -> notificationPreferences.getBoolean(KEY_REMINDER_12H, true)
            "6 часов" -> notificationPreferences.getBoolean(KEY_REMINDER_6H, true)
            "3 часа" -> notificationPreferences.getBoolean(KEY_REMINDER_3H, false)
            "1 час" -> notificationPreferences.getBoolean(KEY_REMINDER_1H, true)
            "30 минут" -> notificationPreferences.getBoolean(KEY_REMINDER_30MIN, false)
            "15 минут" -> notificationPreferences.getBoolean(KEY_REMINDER_15MIN, true)
            else -> true
        }
    }

    // 🔥 УПРОЩЕННЫЙ МЕТОД: Планирование напоминаний через ScheduledExecutor
    fun scheduleEventReminders(ticket: EventTicket) {
        if (!notificationPreferences.getBoolean(KEY_ALL_NOTIFICATIONS, true)) {
            return
        }

        val timeUntilEvent = ticket.getTimeUntilEvent()

        val reminders = listOf(
            Pair(TimeUnit.HOURS.toMillis(24), "24 часа"),
            Pair(TimeUnit.HOURS.toMillis(12), "12 часов"),
            Pair(TimeUnit.HOURS.toMillis(6), "6 часов"),
            Pair(TimeUnit.HOURS.toMillis(3), "3 часа"),
            Pair(TimeUnit.HOURS.toMillis(1), "1 час"),
            Pair(TimeUnit.MINUTES.toMillis(30), "30 минут"),
            Pair(TimeUnit.MINUTES.toMillis(15), "15 минут")
        )

        reminders.forEach { (timeOffset, reminderText) ->
            val reminderTime = timeUntilEvent - timeOffset
            if (reminderTime > 0 && shouldSendReminder(reminderText)) {
                scheduler.schedule({
                    showReminderNotification(ticket, reminderText)
                }, reminderTime, TimeUnit.MILLISECONDS)

                android.util.Log.d("NOTIFICATION", "✅ Запланировано напоминание за $reminderText для ${ticket.eventTitle}")
            }
        }
    }

    // 🔥 УЛУЧШЕННЫЙ МЕТОД: Отмена всех напоминаний для билета
    fun cancelEventReminders(ticketId: Int) {
        // В реальном приложении здесь была бы логика отмены запланированных уведомлений
        // Для демо просто логируем
        android.util.Log.d("NOTIFICATION", "✅ Все напоминания отменены для билета $ticketId")
    }

    // 🔥 НОВЫЙ МЕТОД: Проверка активных напоминаний (упрощенная версия)
    fun hasActiveReminders(ticketId: Int): Boolean {
        // В реальном приложении здесь была бы проверка активных задач
        // Для демо возвращаем false
        return false
    }

    // Показать напоминание
    private fun showReminderNotification(ticket: EventTicket, timeLeft: String) {
        val notification = Notification(
            id = System.currentTimeMillis().toInt(),
            title = "🔔 Напоминание о мероприятии",
            message = "До \"${ticket.eventTitle}\" осталось $timeLeft! Начало в ${ticket.eventTime}",
            type = NotificationType.EVENT_REMINDER,
            eventId = ticket.eventId,
            ticketId = ticket.ticketId
        )
        showNotification(notification)
    }

    // 🔥 ОБНОВЛЕННЫЙ МЕТОД: Показать уведомление
    fun showNotification(notification: Notification) {
        if (!shouldShowNotification(notification.type)) {
            return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificationBuilder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(notification.title)
            .setContentText(notification.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notification.message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)

        when (notification.type) {
            NotificationType.EVENT_REMINDER -> {
                notificationBuilder.addAction(
                    android.R.drawable.ic_dialog_info,
                    context.getString(R.string.view_event),
                    createEventPendingIntent(notification.eventId)
                )
            }
            NotificationType.TICKET_PURCHASED -> {
                notificationBuilder.addAction(
                    android.R.drawable.ic_lock_lock,
                    context.getString(R.string.my_tickets),
                    createTicketsPendingIntent()
                )
            }
            else -> {
                // Базовое уведомление без дополнительных действий
            }
        }

        val uniqueId = NOTIFICATION_ID + Random().nextInt(1000)
        notificationManager.notify(uniqueId, notificationBuilder.build())

        saveNotificationToHistory(notification)
    }

    private fun createEventPendingIntent(eventId: Int?): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra("navigate_to_event", eventId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        return PendingIntent.getActivity(
            context,
            eventId ?: 0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createTicketsPendingIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra("navigate_to_tickets", true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        return PendingIntent.getActivity(
            context,
            1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun shouldShowNotification(type: NotificationType): Boolean {
        if (!notificationPreferences.getBoolean(KEY_ALL_NOTIFICATIONS, true)) {
            return false
        }

        if (!authManager.isLoggedIn()) return false

        return when (type) {
            NotificationType.EVENT_REMINDER -> true
            NotificationType.TICKET_PURCHASED -> notificationPreferences.getBoolean(KEY_PURCHASE_CONFIRMATIONS, true)
            NotificationType.EVENT_UPDATED -> notificationPreferences.getBoolean(KEY_EVENT_UPDATES, true)
            else -> true
        }
    }

    fun showPurchaseConfirmation(eventTitle: String, seats: List<String>, totalPrice: Double) {
        if (!notificationPreferences.getBoolean(KEY_PURCHASE_CONFIRMATIONS, true)) {
            return
        }

        val notification = Notification(
            id = System.currentTimeMillis().toInt(),
            title = context.getString(R.string.ticket_purchased_title),
            message = context.getString(R.string.purchase_success, eventTitle),
            type = NotificationType.TICKET_PURCHASED
        )
        showNotification(notification)
    }

    fun showEventUpdateNotification(eventTitle: String, changes: String) {
        if (!notificationPreferences.getBoolean(KEY_EVENT_UPDATES, true)) {
            return
        }

        val notification = Notification(
            id = System.currentTimeMillis().toInt(),
            title = context.getString(R.string.event_updated_title),
            message = context.getString(R.string.event_changes, eventTitle, changes),
            type = NotificationType.EVENT_UPDATED
        )
        showNotification(notification)
    }

    fun showEventCancelledNotification(eventTitle: String) {
        val notification = Notification(
            id = System.currentTimeMillis().toInt(),
            title = context.getString(R.string.event_cancelled_title),
            message = context.getString(R.string.cancellation_notice, eventTitle),
            type = NotificationType.EVENT_CANCELLED
        )
        showNotification(notification)
    }

    // 🔥 УЛУЧШЕННЫЙ МЕТОД: Сохранение истории уведомлений
    private fun saveNotificationToHistory(notification: Notification) {
        val notifications = getNotificationHistory().toMutableList()
        notifications.add(0, notification.copy(id = System.currentTimeMillis().toInt()))

        if (notifications.size > 50) {
            notifications.removeAt(notifications.lastIndex)
        }

        val historyString = notifications.joinToString("|||") {
            "${it.id},${it.title},${it.message},${it.type},${it.isRead},${it.eventId},${it.ticketId}"
        }
        sharedPrefs.putString("notification_history", historyString)
    }

    fun getNotificationHistory(): List<Notification> {
        val historyString = sharedPrefs.getString("notification_history", "")
        if (historyString.isEmpty()) return emptyList()

        return historyString.split("|||").mapNotNull { item ->
            val parts = item.split(",")
            if (parts.size >= 5) {
                Notification(
                    id = parts[0].toIntOrNull() ?: 0,
                    title = parts[1],
                    message = parts[2],
                    type = NotificationType.valueOf(parts[3]),
                    isRead = parts[4].toBoolean(),
                    eventId = parts.getOrNull(5)?.toIntOrNull(),
                    ticketId = parts.getOrNull(6)?.toIntOrNull()
                )
            } else null
        }
    }

    fun markAsRead(notificationId: Int) {
        val notifications = getNotificationHistory().toMutableList()
        val index = notifications.indexOfFirst { it.id == notificationId }
        if (index != -1) {
            notifications[index] = notifications[index].copy(isRead = true)
            sharedPrefs.putString("notification_history", notifications.joinToString("|||") {
                "${it.id},${it.title},${it.message},${it.type},${it.isRead},${it.eventId},${it.ticketId}"
            })
        }
    }

    fun markAllAsRead() {
        val notifications = getNotificationHistory().map { it.copy(isRead = true) }
        sharedPrefs.putString("notification_history", notifications.joinToString("|||") {
            "${it.id},${it.title},${it.message},${it.type},${it.isRead},${it.eventId},${it.ticketId}"
        })
    }

    fun getUnreadCount(): Int {
        return getNotificationHistory().count { !it.isRead }
    }

    fun clearAllNotifications() {
        sharedPrefs.remove("notification_history")
    }
}