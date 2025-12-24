package com.example.bus2.supabase

import android.content.Context
import com.example.bus2.api.TicketCreateRequest
import com.example.bus2.api.TicketResponse
import com.example.bus2.api.RetrofitClient
import com.example.bus2.utils.AuthManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response

class TicketsRepository(private val context: Context) {

    private val authManager = AuthManager(context)
    private val apiService = RetrofitClient.supabaseApiService

    // 🔥 СОЗДАНИЕ БИЛЕТА В SUPABASE
    suspend fun createTicket(ticketData: TicketCreateRequest): Boolean = withContext(Dispatchers.IO) {
        try {
            val userId = authManager.getUserId()
            if (userId.isEmpty()) {
                println("❌ [TICKETS] User not logged in")
                return@withContext false
            }

            println("🎫 [TICKETS] Creating ticket for user: $userId")
            println("📤 [TICKETS] Sending ticket data: $ticketData")

            val response = apiService.createTicket(ticketData)

            if (response.isSuccessful) {
                println("✅ [TICKETS] Successfully created ticket in Supabase")
                true
            } else {
                val errorCode = response.code()
                val errorBody = response.errorBody()?.string() ?: "No error body"
                println("❌ [TICKETS] Failed to create ticket: $errorCode - $errorBody")
                false
            }
        } catch (e: Exception) {
            println("❌ [TICKETS] Exception creating ticket: ${e.message}")
            e.printStackTrace()
            false
        }
    }

    // 🔥 ПОЛУЧЕНИЕ БИЛЕТОВ ПОЛЬЗОВАТЕЛЯ ИЗ SUPABASE
    suspend fun getUserTickets(): List<TicketResponse> = withContext(Dispatchers.IO) {
        try {
            val userId = authManager.getUserId()
            if (userId.isEmpty()) return@withContext emptyList()

            println("📥 [TICKETS] Getting tickets for user: $userId")

            val response = apiService.getUserTickets(userId)

            if (response.isSuccessful) {
                val tickets = response.body() ?: emptyList()
                println("✅ [TICKETS] Retrieved ${tickets.size} tickets from Supabase")
                tickets
            } else {
                println("❌ [TICKETS] Failed to get tickets: ${response.code()}")
                emptyList()
            }
        } catch (e: Exception) {
            println("❌ [TICKETS] Exception getting tickets: ${e.message}")
            emptyList()
        }
    }

    // 🔥 УДАЛЕНИЕ БИЛЕТА (ВОЗВРАТ)
    suspend fun deleteTicket(ticketId: Int): Boolean = withContext(Dispatchers.IO) {
        try {
            val userId = authManager.getUserId()
            if (userId.isEmpty()) return@withContext false

            println("🗑️ [TICKETS] Deleting ticket $ticketId for user: $userId")
            val response = apiService.deleteTicket(ticketId)

            if (response.isSuccessful) {
                println("✅ [TICKETS] Successfully deleted ticket from Supabase")
                true
            } else {
                println("❌ [TICKETS] Failed to delete ticket: ${response.code()}")
                false
            }
        } catch (e: Exception) {
            println("❌ [TICKETS] Exception deleting ticket: ${e.message}")
            false
        }
    }
}