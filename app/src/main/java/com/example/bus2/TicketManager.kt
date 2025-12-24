package com.example.bus2.utils

import android.content.Context
import android.content.SharedPreferences
import com.example.bus2.api.EventTicket
import com.example.bus2.api.RefundTicket
import com.example.bus2.api.TicketCreateRequest
import com.example.bus2.api.TicketResponse
import com.example.bus2.supabase.TicketsRepository
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

class TicketManager(private val context: Context) {
    private val sharedPreferences: SharedPreferences =
        context.getSharedPreferences("tickets_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val authManager = AuthManager(context)
    private val ticketsRepository = TicketsRepository(context)

    private fun getUserIdKey(): String {
        val userId = authManager.getUserId()
        return "user_tickets_$userId"
    }

    private fun getRefundHistoryKey(): String {
        val userId = authManager.getUserId()
        return "refund_history_$userId"
    }

    // 🔥 ОБНОВЛЕННЫЙ МЕТОД: Добавление билета
    fun addTicket(ticket: EventTicket) {
        // Проверяем авторизацию
        if (!authManager.isLoggedIn()) {
            return
        }

        // 🔥 СНАЧАЛА СОХРАНЯЕМ В ЛОКАЛЬНЫЙ КЭШ
        val tickets = getTickets().toMutableList()
        tickets.add(ticket)
        saveTickets(tickets)

        // 🔥 ПОТОМ ОТПРАВЛЯЕМ В SUPABASE
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val ticketData = TicketCreateRequest(
                    user_id = authManager.getUserId(),
                    event_id = ticket.eventId,
                    event_title = ticket.eventTitle,
                    event_date = ticket.eventDate,
                    event_time = ticket.eventTime,
                    venue = ticket.venue,
                    seats = ticket.seats,
                    quantity = ticket.quantity,
                    total_price = ticket.totalPrice,
                    purchase_date = ticket.purchaseDate
                )

                val success = ticketsRepository.createTicket(ticketData)
                if (success) {
                    println("✅ [TICKETS] Ticket successfully saved to Supabase")
                } else {
                    println("❌ [TICKETS] Failed to save ticket to Supabase, but local cache updated")
                }
            } catch (e: Exception) {
                println("❌ [TICKETS] Exception saving to Supabase: ${e.message}")
            }
        }
    }

    // 🔥 ОБНОВЛЕННЫЙ МЕТОД: Получение билетов
    fun getTickets(): List<EventTicket> {
        if (!authManager.isLoggedIn()) {
            return emptyList()
        }

        val ticketsJson = sharedPreferences.getString(getUserIdKey(), "[]") ?: "[]"
        val type = object : TypeToken<List<EventTicket>>() {}.type
        return gson.fromJson(ticketsJson, type) ?: emptyList()
    }

    // 🔥 ОБНОВЛЕННЫЙ МЕТОД: Удаление билета
    fun removeTicket(ticketId: Int): Boolean {
        if (!authManager.isLoggedIn()) {
            return false
        }

        val tickets = getTickets().toMutableList()
        val ticketToRemove = tickets.find { it.ticketId == ticketId }

        if (ticketToRemove != null) {
            // Сохраняем информацию о возврате
            saveRefundRecord(ticketToRemove)

            // Удаляем из локального кэша
            tickets.removeAll { it.ticketId == ticketId }
            saveTickets(tickets)

            // 🔥 УДАЛЯЕМ ИЗ SUPABASE
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val success = ticketsRepository.deleteTicket(ticketId)
                    if (success) {
                        println("✅ [TICKETS] Ticket successfully deleted from Supabase")
                    } else {
                        println("❌ [TICKETS] Failed to delete ticket from Supabase, but local cache updated")
                    }
                } catch (e: Exception) {
                    println("❌ [TICKETS] Exception deleting from Supabase: ${e.message}")
                }
            }

            return true
        }
        return false
    }

    // 🔥 НОВЫЙ МЕТОД: Синхронизация с Supabase
    suspend fun syncTicketsWithSupabase() {
        if (!authManager.isLoggedIn()) {
            return
        }

        try {
            println("🔄 [TICKETS] Starting sync with Supabase...")

            // Получаем билеты из Supabase
            val supabaseTickets = ticketsRepository.getUserTickets()

            if (supabaseTickets.isNotEmpty()) {
                // Конвертируем в EventTicket
                val convertedTickets = supabaseTickets.map { it.toEventTicket() }

                // Сохраняем в локальный кэш
                saveTickets(convertedTickets)

                println("✅ [TICKETS] Sync completed: ${convertedTickets.size} tickets from Supabase")
            } else {
                println("🔄 [TICKETS] No tickets from Supabase, using local cache")
            }

        } catch (e: Exception) {
            println("❌ [TICKETS] Sync failed: ${e.message}")
        }
    }

    // 🔥 ВСПОМОГАТЕЛЬНЫЙ МЕТОД: Конвертация TicketResponse в EventTicket
    private fun TicketResponse.toEventTicket(): EventTicket {
        return EventTicket(
            ticketId = this.id,
            eventId = this.event_id,
            eventTitle = this.event_title,
            eventCategory = getEventCategoryFromTitle(this.event_title),
            venue = this.venue,
            eventDate = this.event_date,
            eventTime = this.event_time,
            quantity = this.quantity,
            totalPrice = this.total_price,
            purchaseDate = this.purchase_date,
            seats = this.seats
        )
    }

    // 🔥 ВСПОМОГАТЕЛЬНЫЙ МЕТОД: Определение категории по названию
    private fun getEventCategoryFromTitle(title: String): String {
        return when {
            title.contains("рок", ignoreCase = true) ||
                    title.contains("джаз", ignoreCase = true) ||
                    title.contains("классика", ignoreCase = true) ||
                    title.contains("концерт", ignoreCase = true) -> "Музыка"
            title.contains("футбол", ignoreCase = true) ||
                    title.contains("баскетбол", ignoreCase = true) ||
                    title.contains("хоккей", ignoreCase = true) ||
                    title.contains("теннис", ignoreCase = true) ||
                    title.contains("спорт", ignoreCase = true) -> "Спорт"
            title.contains("кино", ignoreCase = true) ||
                    title.contains("фильм", ignoreCase = true) ||
                    title.contains("премьера", ignoreCase = true) -> "Кино"
            title.contains("театр", ignoreCase = true) ||
                    title.contains("балет", ignoreCase = true) ||
                    title.contains("драма", ignoreCase = true) -> "Театр"
            title.contains("стендап", ignoreCase = true) ||
                    title.contains("юмор", ignoreCase = true) ||
                    title.contains("комедия", ignoreCase = true) -> "Стендап"
            title.contains("детск", ignoreCase = true) ||
                    title.contains("мульт", ignoreCase = true) -> "Детям"
            title.contains("выставка", ignoreCase = true) ||
                    title.contains("арт", ignoreCase = true) -> "Выставки"
            else -> "Разное"
        }
    }

    // 🔥 СОВМЕСТИМОСТЬ: Старые методы для обратной совместимости
    fun getUserTickets(): List<EventTicket> = getTickets()

    fun refundTicket(ticketId: Int): Boolean = removeTicket(ticketId)

    fun getActiveTickets(): List<EventTicket> {
        return getTickets().filter { it.isActive() }
    }

    fun getPastTickets(): List<EventTicket> {
        return getTickets().filter { it.isEventPassed() }
    }

    private fun saveRefundRecord(ticket: EventTicket) {
        val refunds = getRefundHistory().toMutableList()
        val refundTicket = RefundTicket(
            originalTicketId = ticket.ticketId,
            eventTitle = ticket.eventTitle,
            eventDate = ticket.eventDate,
            eventTime = ticket.eventTime,
            refundAmount = calculateRefundAmount(ticket),
            refundDate = System.currentTimeMillis(),
            seats = ticket.seats
        )
        refunds.add(refundTicket)

        val refundsJson = gson.toJson(refunds)
        sharedPreferences.edit().putString(getRefundHistoryKey(), refundsJson).apply()
    }

    // 🔥 ИСПРАВЛЕННЫЙ МЕТОД: Получение истории возвратов
    fun getRefundHistory(): List<RefundTicket> {
        if (!authManager.isLoggedIn()) {
            return emptyList()
        }

        val refundsJson = sharedPreferences.getString(getRefundHistoryKey(), "[]") ?: "[]"
        val type = object : TypeToken<List<RefundTicket>>() {}.type
        return gson.fromJson(refundsJson, type) ?: emptyList()
    }

    private fun calculateRefundAmount(ticket: EventTicket): Double {
        val timeUntilEvent = ticket.getTimeUntilEvent()
        val hoursUntilEvent = TimeUnit.MILLISECONDS.toHours(timeUntilEvent)

        return when {
            hoursUntilEvent > 72 -> ticket.totalPrice * 0.8
            hoursUntilEvent > 24 -> ticket.totalPrice * 0.5
            else -> 0.0
        }
    }

    private fun saveTickets(tickets: List<EventTicket>) {
        val ticketsJson = gson.toJson(tickets)
        sharedPreferences.edit().putString(getUserIdKey(), ticketsJson).apply()
    }

    fun clearUserTickets() {
        sharedPreferences.edit().remove(getUserIdKey()).apply()
        sharedPreferences.edit().remove(getRefundHistoryKey()).apply()
    }

    fun canRefundTicket(ticket: EventTicket): Boolean {
        val timeUntilEvent = ticket.getTimeUntilEvent()
        val hoursUntilEvent = TimeUnit.MILLISECONDS.toHours(timeUntilEvent)
        return hoursUntilEvent > 24
    }

    fun getRefundAmount(ticket: EventTicket): Double {
        return calculateRefundAmount(ticket)
    }

    fun getNextEvent(): EventTicket? {
        return getActiveTickets()
            .minByOrNull { it.getTimeUntilEvent() }
    }
}