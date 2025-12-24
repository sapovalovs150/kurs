package com.example.bus2

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.bus2.api.EventTicket
import com.example.bus2.utils.NotificationManager
import com.example.bus2.utils.TicketManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TicketsFragment : Fragment() {

    private lateinit var rvTickets: RecyclerView
    private lateinit var tvNoTickets: TextView
    private lateinit var tvSuccessMessage: TextView
    private lateinit var btnActiveTickets: Button
    private lateinit var btnPastTickets: Button
    private lateinit var btnNotificationSettings: Button
    private lateinit var ticketsAdapter: TicketsAdapter
    private lateinit var ticketManager: TicketManager
    private lateinit var notificationManager: NotificationManager

    private var currentTab: TicketTab = TicketTab.ACTIVE

    private enum class TicketTab {
        ACTIVE, PAST
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_tickets, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        ticketManager = TicketManager(requireContext())
        notificationManager = NotificationManager(requireContext())
        initViews(view)
        setupAdapters()
        setupClickListeners()

        // Синхронизация с Supabase
        CoroutineScope(Dispatchers.IO).launch {
            ticketManager.syncTicketsWithSupabase()
            withContext(Dispatchers.Main) {
                loadTickets()
            }
        }

        arguments?.getBoolean("showSuccessMessage")?.let {
            if (it) {
                showSuccessMessage()
            }
        }
    }

    private fun initViews(view: View) {
        rvTickets = view.findViewById(R.id.rvTickets)
        tvNoTickets = view.findViewById(R.id.tvNoTickets)
        tvSuccessMessage = view.findViewById(R.id.tvSuccessMessage)
        btnActiveTickets = view.findViewById(R.id.btnActiveTickets)
        btnPastTickets = view.findViewById(R.id.btnPastTickets)
        btnNotificationSettings = view.findViewById(R.id.btnNotificationSettings)
    }

    private fun setupAdapters() {
        ticketsAdapter = TicketsAdapter(emptyList(), ticketManager) { ticket ->
            onTicketClick(ticket)
        }

        rvTickets.layoutManager = LinearLayoutManager(requireContext())
        rvTickets.adapter = ticketsAdapter
    }

    private fun setupClickListeners() {
        btnActiveTickets.setOnClickListener {
            switchToTab(TicketTab.ACTIVE)
        }

        btnPastTickets.setOnClickListener {
            switchToTab(TicketTab.PAST)
        }

        btnNotificationSettings.setOnClickListener {
            showNotificationSettings()
        }
    }

    private fun switchToTab(tab: TicketTab) {
        currentTab = tab

        when (tab) {
            TicketTab.ACTIVE -> {
                btnActiveTickets.setBackgroundColor(resources.getColor(R.color.holo_blue_light, null))
                btnActiveTickets.setTextColor(resources.getColor(android.R.color.white, null))
                btnPastTickets.setBackgroundColor(resources.getColor(android.R.color.transparent, null))
                btnPastTickets.setTextColor(resources.getColor(android.R.color.black, null))
            }
            TicketTab.PAST -> {
                btnPastTickets.setBackgroundColor(resources.getColor(R.color.holo_blue_light, null))
                btnPastTickets.setTextColor(resources.getColor(android.R.color.white, null))
                btnActiveTickets.setBackgroundColor(resources.getColor(android.R.color.transparent, null))
                btnActiveTickets.setTextColor(resources.getColor(android.R.color.black, null))
            }
        }

        loadTickets()
    }

    private fun loadTickets() {
        val tickets = when (currentTab) {
            TicketTab.ACTIVE -> ticketManager.getActiveTickets()
            TicketTab.PAST -> ticketManager.getPastTickets()
        }

        updateTicketsUI(tickets)
    }

    private fun updateTicketsUI(tickets: List<EventTicket>) {
        if (tickets.isEmpty()) {
            tvNoTickets.visibility = View.VISIBLE
            rvTickets.visibility = View.GONE

            val message = when (currentTab) {
                TicketTab.ACTIVE -> "У вас пока нет активных билетов"
                TicketTab.PAST -> "У вас пока нет прошедших мероприятий"
            }
            tvNoTickets.text = message
        } else {
            tvNoTickets.visibility = View.GONE
            rvTickets.visibility = View.VISIBLE
            ticketsAdapter.updateTickets(tickets)
        }
    }

    private fun onTicketClick(ticket: EventTicket) {
        if (ticket.isActive()) {
            showRefundConfirmation(ticket)
        } else {
            showTicketDetails(ticket)
        }
    }

    private fun showTicketDetails(ticket: EventTicket) {
        val hasReminders = notificationManager.hasActiveReminders(ticket.ticketId)

        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Детали билета")
        builder.setMessage(
            """
            🎭 Мероприятие: ${ticket.eventTitle}
            📅 Дата: ${ticket.eventDate}
            🕒 Время: ${ticket.eventTime}
            📍 Место: ${ticket.venue}
            💺 Места: ${ticket.seats.joinToString(", ")}
            💰 Цена: ${ticket.totalPrice.toInt()} руб.
            👥 Количество: ${ticket.quantity}
            🔔 Напоминания: ${if (hasReminders) "✅ Активны" else "❌ Не активны"}
            🏷️ Статус: ${if (ticket.isEventPassed()) "✅ Завершено" else "🔵 Активное"}
            """.trimIndent()
        )

        // Управление напоминаниями для активных билетов
        if (ticket.isActive() && !ticket.isEventPassed()) {
            if (hasReminders) {
                builder.setNeutralButton("🔕 Отключить напоминания") { dialog, _ ->
                    notificationManager.cancelEventReminders(ticket.ticketId)
                    Toast.makeText(requireContext(), "Напоминания отключены", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                }
            } else {
                builder.setNeutralButton("🔔 Включить напоминания") { dialog, _ ->
                    notificationManager.scheduleEventReminders(ticket)
                    Toast.makeText(requireContext(), "Напоминания включены", Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                }
            }
        }

        builder.setPositiveButton("Закрыть") { dialog, _ ->
            dialog.dismiss()
        }

        builder.show()
    }

    private fun showRefundConfirmation(ticket: EventTicket) {
        val canRefund = ticketManager.canRefundTicket(ticket)
        val refundAmount = ticketManager.getRefundAmount(ticket)
        val hasReminders = notificationManager.hasActiveReminders(ticket.ticketId)

        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Возврат билета")

        if (canRefund) {
            builder.setMessage(
                """
                Вы уверены, что хотите вернуть билет на "${ticket.eventTitle}"?
                
                💸 Сумма возврата: ${refundAmount.toInt()} руб.
                💺 Места: ${ticket.seats.joinToString(", ")}
                🔔 Напоминания: ${if (hasReminders) "✅ Будут отменены" else "❌ Не активны"}
                
                🔥 Билет будет удален из Supabase и локального кэша
                """.trimIndent()
            )

            builder.setPositiveButton("Вернуть") { dialog, _ ->
                refundTicket(ticket)
                dialog.dismiss()
            }
        } else {
            builder.setMessage(
                """
                Возврат билета на "${ticket.eventTitle}" невозможен.
                
                ❌ До мероприятия осталось менее 24 часов
                💺 Места: ${ticket.seats.joinToString(", ")}
                """.trimIndent()
            )

            builder.setPositiveButton("Понятно") { dialog, _ ->
                dialog.dismiss()
            }
        }

        builder.setNegativeButton("Отмена") { dialog, _ ->
            dialog.dismiss()
        }

        builder.show()
    }

    private fun refundTicket(ticket: EventTicket) {
        val success = ticketManager.removeTicket(ticket.ticketId)
        if (success) {
            // 🔥 ОТМЕНА НАПОМИНАНИЙ ПРИ ВОЗВРАТЕ
            notificationManager.cancelEventReminders(ticket.ticketId)
            Toast.makeText(requireContext(), "✅ Билет возвращен, напоминания отменены", Toast.LENGTH_SHORT).show()

            loadTickets()

            CoroutineScope(Dispatchers.IO).launch {
                kotlinx.coroutines.delay(1000)
                withContext(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "📡 Данные синхронизированы с облаком", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            Toast.makeText(requireContext(), "❌ Ошибка при возврате билета", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showSuccessMessage() {
        tvSuccessMessage.visibility = View.VISIBLE
        tvSuccessMessage.text = "✅ Билет успешно куплен и сохранен в облако!"

        rvTickets.postDelayed({
            tvSuccessMessage.visibility = View.GONE
        }, 5000)
    }

    private fun showNotificationSettings() {
        showNotificationSettingsDialog()
    }

    // 🔥 ДИАЛОГ НАСТРОЕК УВЕДОМЛЕНИЙ
    private fun showNotificationSettingsDialog() {
        val currentSettings = notificationManager.getNotificationSettings()

        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_notification_settings, null)

        // Находим все Switch элементы
        val switchNotifications = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchNotifications)
        val switchReminder24h = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchReminder24h)
        val switchReminder12h = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchReminder12h)
        val switchReminder6h = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchReminder6h)
        val switchReminder3h = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchReminder3h)
        val switchReminder1h = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchReminder1h)
        val switchReminder30min = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchReminder30min)
        val switchReminder15min = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchReminder15min)
        val switchPurchaseConfirmations = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchPurchaseConfirmations)
        val switchEventUpdates = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchEventUpdates)

        // Устанавливаем текущие значения
        switchNotifications.isChecked = currentSettings[NotificationManager.KEY_ALL_NOTIFICATIONS] ?: true
        switchReminder24h.isChecked = currentSettings[NotificationManager.KEY_REMINDER_24H] ?: true
        switchReminder12h.isChecked = currentSettings[NotificationManager.KEY_REMINDER_12H] ?: true
        switchReminder6h.isChecked = currentSettings[NotificationManager.KEY_REMINDER_6H] ?: true
        switchReminder3h.isChecked = currentSettings[NotificationManager.KEY_REMINDER_3H] ?: false
        switchReminder1h.isChecked = currentSettings[NotificationManager.KEY_REMINDER_1H] ?: true
        switchReminder30min.isChecked = currentSettings[NotificationManager.KEY_REMINDER_30MIN] ?: false
        switchReminder15min.isChecked = currentSettings[NotificationManager.KEY_REMINDER_15MIN] ?: true
        switchPurchaseConfirmations.isChecked = currentSettings[NotificationManager.KEY_PURCHASE_CONFIRMATIONS] ?: true
        switchEventUpdates.isChecked = currentSettings[NotificationManager.KEY_EVENT_UPDATES] ?: true

        // Блокируем дочерние настройки если основные уведомления выключены
        val childSwitches = listOf(
            switchReminder24h, switchReminder12h, switchReminder6h, switchReminder3h,
            switchReminder1h, switchReminder30min, switchReminder15min,
            switchPurchaseConfirmations, switchEventUpdates
        )

        switchNotifications.setOnCheckedChangeListener { _, isChecked ->
            childSwitches.forEach { it.isEnabled = isChecked }
        }

        // Применяем начальное состояние
        childSwitches.forEach { it.isEnabled = switchNotifications.isChecked }

        // Находим кнопки сохранения и отмены
        val btnSaveSettings = dialogView.findViewById<Button>(R.id.btnSaveSettings)
        val btnCancelSettings = dialogView.findViewById<Button>(R.id.btnCancelSettings)

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("🔔 Настройки уведомлений")
            .setView(dialogView)
            .create()

        btnSaveSettings.setOnClickListener {
            val newSettings = mapOf(
                NotificationManager.KEY_ALL_NOTIFICATIONS to switchNotifications.isChecked,
                NotificationManager.KEY_REMINDER_24H to switchReminder24h.isChecked,
                NotificationManager.KEY_REMINDER_12H to switchReminder12h.isChecked,
                NotificationManager.KEY_REMINDER_6H to switchReminder6h.isChecked,
                NotificationManager.KEY_REMINDER_3H to switchReminder3h.isChecked,
                NotificationManager.KEY_REMINDER_1H to switchReminder1h.isChecked,
                NotificationManager.KEY_REMINDER_30MIN to switchReminder30min.isChecked,
                NotificationManager.KEY_REMINDER_15MIN to switchReminder15min.isChecked,
                NotificationManager.KEY_PURCHASE_CONFIRMATIONS to switchPurchaseConfirmations.isChecked,
                NotificationManager.KEY_EVENT_UPDATES to switchEventUpdates.isChecked
            )

            notificationManager.saveNotificationSettings(newSettings)
            Toast.makeText(requireContext(), "✅ Настройки сохранены", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        btnCancelSettings.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    override fun onResume() {
        super.onResume()

        println("🔄 [TICKETS] Fragment resumed, syncing with Supabase...")
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ticketManager.syncTicketsWithSupabase()
                withContext(Dispatchers.Main) {
                    loadTickets()
                    println("✅ [TICKETS] Sync completed")
                }
            } catch (e: Exception) {
                println("❌ [TICKETS] Sync failed: ${e.message}")
                withContext(Dispatchers.Main) {
                    loadTickets()
                }
            }
        }

        if (!::btnActiveTickets.isInitialized) {
            return
        }
        switchToTab(TicketTab.ACTIVE)
    }
}