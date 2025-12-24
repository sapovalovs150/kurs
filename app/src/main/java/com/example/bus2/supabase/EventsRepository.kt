package com.example.bus2.supabase

import com.example.bus2.api.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.*

class EventsRepository {

    suspend fun getAllEvents(): SupabaseListResponse<Event> = withContext(Dispatchers.IO) {
        return@withContext try {
            println("🔍 [DEBUG] Starting getAllEvents request...")
            println("🔍 [DEBUG] URL: https://zurfcsdkuigchuqdqxrj.supabase.co/rest/v1/events?select=*&order=event_date.asc")

            val response: Response<List<SupabaseEvent>> =
                RetrofitClient.supabaseApiService.getEvents()

            println("🔍 [DEBUG] Response code: ${response.code()}")
            println("🔍 [DEBUG] Response message: ${response.message()}")
            println("🔍 [DEBUG] Response isSuccessful: ${response.isSuccessful}")

            if (response.isSuccessful) {
                val supabaseEvents = response.body() ?: emptyList()
                println("🔍 [DEBUG] Received ${supabaseEvents.size} events from Supabase")

                if (supabaseEvents.isEmpty()) {
                    println("🔍 [DEBUG] No events found in database - table might be empty")
                } else {
                    // Логируем первые 3 события для отладки
                    supabaseEvents.take(3).forEachIndexed { index, event ->
                        println("🔍 [DEBUG] Event $index: ID=${event.id}, Title='${event.title}', Category='${event.category}'")
                    }
                }

                val events = supabaseEvents.map { it.toEvent() }
                SupabaseListResponse(data = events)
            } else {
                val errorBody = response.errorBody()?.string() ?: "No error body"
                println("🔍 [DEBUG] Error response body: $errorBody")
                println("🔍 [DEBUG] Error headers: ${response.headers()}")

                when (response.code()) {
                    401 -> SupabaseListResponse(error = "Ошибка аутентификации (401) - проверьте API ключ")
                    404 -> SupabaseListResponse(error = "Таблица не найдена (404) - проверьте название таблицы")
                    500 -> SupabaseListResponse(error = "Ошибка сервера (500)")
                    else -> SupabaseListResponse(error = "HTTP ${response.code()}: ${response.message()}")
                }
            }
        } catch (e: Exception) {
            println("🔍 [DEBUG] Exception in getAllEvents: ${e.message}")
            e.printStackTrace()
            SupabaseListResponse(error = "Сетевая ошибка: ${e.message}")
        }
    }

    suspend fun searchEvents(
        query: String? = null,
        category: String? = null,
        date: String? = null
    ): SupabaseListResponse<Event> = withContext(Dispatchers.IO) {
        return@withContext try {
            println("🔍 [DEBUG] Starting searchEvents: query='$query', category='$category', date='$date'")

            val response: Response<List<SupabaseEvent>> =
                RetrofitClient.supabaseApiService.searchEvents(
                    title = if (!query.isNullOrEmpty()) "ilike.%$query%" else null,
                    category = category,
                    date = date
                )

            println("🔍 [DEBUG] Search response code: ${response.code()}")

            if (response.isSuccessful) {
                var supabaseEvents = response.body() ?: emptyList()
                println("🔍 [DEBUG] Search found ${supabaseEvents.size} events")

                // Дополнительная фильтрация на клиенте для сложных запросов
                if (!query.isNullOrEmpty()) {
                    supabaseEvents = supabaseEvents.filter { event ->
                        event.title.contains(query, ignoreCase = true) ||
                                event.venue.contains(query, ignoreCase = true) ||
                                event.description?.contains(query, ignoreCase = true) == true
                    }
                    println("🔍 [DEBUG] After client filtering: ${supabaseEvents.size} events")
                }

                val events = supabaseEvents.map { it.toEvent() }
                SupabaseListResponse(data = events)
            } else {
                val errorBody = response.errorBody()?.string() ?: "No error body"
                println("🔍 [DEBUG] Search error: $errorBody")
                SupabaseListResponse(error = "Ошибка поиска: ${response.code()}")
            }
        } catch (e: Exception) {
            println("🔍 [DEBUG] Exception in searchEvents: ${e.message}")
            SupabaseListResponse(error = "Ошибка сети при поиске: ${e.message}")
        }
    }

    suspend fun getEventsByCategory(category: String): SupabaseListResponse<Event> = withContext(Dispatchers.IO) {
        return@withContext try {
            println("🔍 [DEBUG] Getting events by category: $category")

            val response: Response<List<SupabaseEvent>> =
                RetrofitClient.supabaseApiService.getEventsByCategory(category)

            println("🔍 [DEBUG] Category response code: ${response.code()}")

            if (response.isSuccessful) {
                val supabaseEvents = response.body() ?: emptyList()
                println("🔍 [DEBUG] Found ${supabaseEvents.size} events in category '$category'")

                val events = supabaseEvents.map { it.toEvent() }
                SupabaseListResponse(data = events)
            } else {
                SupabaseListResponse(error = "Ошибка загрузки категории: ${response.code()}")
            }
        } catch (e: Exception) {
            println("🔍 [DEBUG] Exception in getEventsByCategory: ${e.message}")
            SupabaseListResponse(error = "Ошибка сети: ${e.message}")
        }
    }

    suspend fun getTodayEvents(): SupabaseListResponse<Event> = withContext(Dispatchers.IO) {
        return@withContext try {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                .format(Date())
            println("🔍 [DEBUG] Getting today's events: $today")

            val response: Response<List<SupabaseEvent>> =
                RetrofitClient.supabaseApiService.getEventsByDate(today)

            println("🔍 [DEBUG] Today events response code: ${response.code()}")

            if (response.isSuccessful) {
                val supabaseEvents = response.body() ?: emptyList()
                println("🔍 [DEBUG] Found ${supabaseEvents.size} events for today")

                val events = supabaseEvents.map { it.toEvent() }
                SupabaseListResponse(data = events)
            } else {
                SupabaseListResponse(error = "Ошибка загрузки событий на сегодня")
            }
        } catch (e: Exception) {
            println("🔍 [DEBUG] Exception in getTodayEvents: ${e.message}")
            SupabaseListResponse(error = "Ошибка сети: ${e.message}")
        }
    }

    suspend fun getPopularEvents(limit: Int = 4): SupabaseListResponse<Event> = withContext(Dispatchers.IO) {
        return@withContext try {
            println("🔍 [DEBUG] Getting popular events, limit: $limit")

            val response: Response<List<SupabaseEvent>> =
                RetrofitClient.supabaseApiService.getEventsWithLimit(limit)

            println("🔍 [DEBUG] Popular events response code: ${response.code()}")

            if (response.isSuccessful) {
                val supabaseEvents = response.body() ?: emptyList()
                println("🔍 [DEBUG] Found ${supabaseEvents.size} popular events")

                val events = supabaseEvents.map { it.toEvent() }
                SupabaseListResponse(data = events)
            } else {
                SupabaseListResponse(error = "Ошибка загрузки популярных событий")
            }
        } catch (e: Exception) {
            println("🔍 [DEBUG] Exception in getPopularEvents: ${e.message}")
            SupabaseListResponse(error = "Ошибка сети: ${e.message}")
        }
    }

    suspend fun getEventById(eventId: Int): Event? = withContext(Dispatchers.IO) {
        return@withContext try {
            println("🔍 [DEBUG] Getting event by ID: $eventId")

            val response: Response<List<SupabaseEvent>> =
                RetrofitClient.supabaseApiService.getEventById(eventId)

            if (response.isSuccessful) {
                val supabaseEvents = response.body()
                val event = supabaseEvents?.firstOrNull()?.toEvent()
                println("🔍 [DEBUG] Event found: ${event != null}")
                event
            } else {
                println("🔍 [DEBUG] Event not found, response code: ${response.code()}")
                null
            }
        } catch (e: Exception) {
            println("🔍 [DEBUG] Exception in getEventById: ${e.message}")
            null
        }
    }

    suspend fun updateEventSeats(eventId: Int, newAvailableSeats: Int): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            println("🔍 [DEBUG] Updating event seats: ID=$eventId, seats=$newAvailableSeats")

            val updateData = mapOf("available_seats" to newAvailableSeats)
            val response: Response<List<SupabaseEvent>> =
                RetrofitClient.supabaseApiService.updateEventSeats(eventId, updateData)

            val success = response.isSuccessful
            println("🔍 [DEBUG] Update seats success: $success")
            success
        } catch (e: Exception) {
            println("🔍 [DEBUG] Exception in updateEventSeats: ${e.message}")
            false
        }
    }

    // 🔧 ТЕСТОВЫЙ МЕТОД ДЛЯ ДИАГНОСТИКИ
    suspend fun testConnection(): String = withContext(Dispatchers.IO) {
        return@withContext try {
            println("🔍 [TEST] Testing connection to Supabase...")

            val response: Response<List<SupabaseEvent>> =
                RetrofitClient.supabaseApiService.getEvents()

            val result = when {
                response.isSuccessful -> "SUCCESS: Connected successfully (${response.code()}) - Received ${response.body()?.size ?: 0} events"
                response.code() == 401 -> "ERROR: Authentication failed (401) - Check API key"
                response.code() == 404 -> "ERROR: Table not found (404) - Check table name"
                response.code() == 500 -> "ERROR: Server error (500)"
                else -> "ERROR: HTTP ${response.code()} - ${response.message()}"
            }

            println("🔍 [TEST] Connection test result: $result")
            result
        } catch (e: Exception) {
            val error = "EXCEPTION: ${e.message}"
            println("🔍 [TEST] Connection test failed: $error")
            error
        }
    }
}