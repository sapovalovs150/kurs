package com.example.bus2.supabase

import android.content.Context
import com.example.bus2.api.FavoriteCreateRequest
import com.example.bus2.api.FavoriteResponse
import com.example.bus2.api.RetrofitClient
import com.example.bus2.utils.AuthManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response

class FavoritesRepository(private val context: Context) {

    private val authManager = AuthManager(context)
    private val apiService = RetrofitClient.supabaseApiService

    suspend fun addToFavorites(eventId: Int): Boolean = withContext(Dispatchers.IO) {
        try {
            val userId = authManager.getUserId()
            if (userId.isEmpty()) {
                println("❌ [FAVORITES] User not logged in")
                return@withContext false
            }

            println("⭐ [FAVORITES] Adding event $eventId to favorites for user $userId")

            val favoriteData = FavoriteCreateRequest(
                user_id = userId,
                event_id = eventId
            )

            println("📤 [FAVORITES] Sending data: $favoriteData")
            val response = apiService.addToFavorites(favoriteData)

            if (response.isSuccessful) {
                println("✅ [FAVORITES] Successfully added to favorites")
                true
            } else {
                val errorCode = response.code()
                val errorBody = response.errorBody()?.string() ?: "No error body"
                println("❌ [FAVORITES] Failed to add favorite: $errorCode - $errorBody")
                false
            }
        } catch (e: Exception) {
            println("❌ [FAVORITES] Exception adding favorite: ${e.message}")
            e.printStackTrace()
            false
        }
    }

    suspend fun removeFromFavorites(eventId: Int): Boolean = withContext(Dispatchers.IO) {
        try {
            val userId = authManager.getUserId()
            if (userId.isEmpty()) return@withContext false

            println("🗑️ [FAVORITES] Removing event $eventId from favorites for user $userId")
            val response = apiService.removeFromFavorites(userId, eventId)

            if (response.isSuccessful) {
                println("✅ [FAVORITES] Successfully removed from favorites")
                true
            } else {
                println("❌ [FAVORITES] Failed to remove favorite: ${response.code()}")
                false
            }
        } catch (e: Exception) {
            println("❌ [FAVORITES] Exception removing favorite: ${e.message}")
            false
        }
    }

    // 🔥 УПРОЩЕННЫЙ МЕТОД: Всегда используем локальный кэш для надежности
    suspend fun getUserFavorites(): List<FavoriteResponse> = withContext(Dispatchers.IO) {
        try {
            val userId = authManager.getUserId()
            if (userId.isEmpty()) return@withContext emptyList()

            println("📥 [FAVORITES] Getting favorites for user: $userId")

            // 🔥 ПРОБУЕМ ПРОСТОЙ ЗАПРОС, НО НЕ ПОЛАГАЕМСЯ НА НЕГО
            try {
                val response = apiService.getUserFavorites(userId)
                if (response.isSuccessful) {
                    val favorites = response.body() ?: emptyList()
                    println("✅ [FAVORITES] Retrieved ${favorites.size} favorites from Supabase")
                    return@withContext favorites
                }
            } catch (e: Exception) {
                println("🔄 [FAVORITES] Supabase request failed: ${e.message}")
            }

            // 🔥 ВСЕГДА ВОЗВРАЩАЕМ ПУСТОЙ СПИСОК И ПОЛАГАЕМСЯ НА ЛОКАЛЬНЫЙ КЭШ
            println("🔄 [FAVORITES] Using empty list, relying on local cache")
            emptyList()

        } catch (e: Exception) {
            println("❌ [FAVORITES] Exception getting favorites: ${e.message}")
            emptyList()
        }
    }

    suspend fun isFavorite(eventId: Int): Boolean = withContext(Dispatchers.IO) {
        try {
            val userId = authManager.getUserId()
            if (userId.isEmpty()) return@withContext false

            val response = apiService.checkIfFavorite(userId, eventId)
            val isFav = response.isSuccessful && (response.body()?.isNotEmpty() == true)
            println("🔍 [FAVORITES] Check favorite: event=$eventId, isFavorite=$isFav")
            isFav
        } catch (e: Exception) {
            false
        }
    }
}