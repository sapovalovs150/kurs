package com.example.bus2.utils

import android.content.Context
import android.content.SharedPreferences
import android.widget.Toast
import com.example.bus2.supabase.FavoritesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FavoriteManager(private val context: Context) {
    private val sharedPreferences: SharedPreferences =
        context.getSharedPreferences("favorites_prefs", Context.MODE_PRIVATE)
    private val authManager = AuthManager(context)
    private val favoritesRepository = FavoritesRepository(context)

    private fun getUserIdKey(): String {
        val userId = authManager.getUserId()
        return "favorite_events_$userId"
    }

    // 🔥 ОБНОВЛЕННЫЙ МЕТОД: Добавление в избранное
    fun addToFavorites(eventId: Int) {
        if (!authManager.isUserLoggedInLegacy()) {
            showToast("Войдите в аккаунт для добавления в избранное")
            return
        }

        println("⭐ [FAVORITES] Adding event $eventId to favorites")

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // 🔥 СНАЧАЛА ОБНОВЛЯЕМ ЛОКАЛЬНЫЙ КЭШ
                updateLocalCache(eventId, add = true)

                // 🔥 ПОТОМ ОТПРАВЛЯЕМ В SUPABASE
                val success = favoritesRepository.addToFavorites(eventId)

                if (success) {
                    println("✅ [FAVORITES] Successfully added event $eventId")
                } else {
                    println("❌ [FAVORITES] Failed to add event $eventId to Supabase, but local cache updated")
                }
            } catch (e: Exception) {
                println("❌ [FAVORITES] Exception: ${e.message}")
                // 🔥 ДАЖЕ ПРИ ОШИБКЕ ЛОКАЛЬНЫЙ КЭШ ОБНОВЛЕН
            }
        }
    }

    // 🔥 ОБНОВЛЕННЫЙ МЕТОД: Удаление из избранного
    fun removeFromFavorites(eventId: Int) {
        if (!authManager.isUserLoggedInLegacy()) {
            return
        }

        println("⭐ [FAVORITES] Removing event $eventId from favorites")

        CoroutineScope(Dispatchers.IO).launch {
            try {
                // 🔥 СНАЧАЛА ОБНОВЛЯЕМ ЛОКАЛЬНЫЙ КЭШ
                updateLocalCache(eventId, add = false)

                // 🔥 ПОТОМ ОТПРАВЛЯЕМ В SUPABASE
                val success = favoritesRepository.removeFromFavorites(eventId)

                if (success) {
                    println("✅ [FAVORITES] Successfully removed event $eventId")
                } else {
                    println("❌ [FAVORITES] Failed to remove event $eventId from Supabase, but local cache updated")
                }
            } catch (e: Exception) {
                println("❌ [FAVORITES] Exception: ${e.message}")
                // 🔥 ДАЖЕ ПРИ ОШИБКЕ ЛОКАЛЬНЫЙ КЭШ ОБНОВЛЕН
            }
        }
    }

    // 🔥 ВСПОМОГАТЕЛЬНЫЙ МЕТОД: Обновление локального кэша
    private fun updateLocalCache(eventId: Int, add: Boolean) {
        val favorites = getFavorites().toMutableSet()

        if (add) {
            favorites.add(eventId)
        } else {
            favorites.remove(eventId)
        }

        sharedPreferences.edit()
            .putStringSet(getUserIdKey(), favorites.map { it.toString() }.toSet())
            .apply()

        println("💾 [FAVORITES] Local cache updated: $favorites")
    }

    // 🔥 ПРОВЕРКА ИЗБРАННОГО
    fun isFavorite(eventId: Int): Boolean {
        if (!authManager.isUserLoggedInLegacy()) {
            return false
        }
        return getFavorites().contains(eventId)
    }

    fun getFavorites(): Set<Int> {
        if (!authManager.isUserLoggedInLegacy()) {
            return emptySet()
        }
        return sharedPreferences.getStringSet(getUserIdKey(), emptySet())
            ?.map { it.toIntOrNull() }
            ?.filterNotNull()
            ?.toSet() ?: emptySet()
    }

    // 🔥 УПРОЩЕННАЯ СИНХРОНИЗАЦИЯ
    suspend fun syncFavoritesWithSupabase() {
        if (!authManager.isUserLoggedInLegacy()) {
            return
        }

        try {
            println("🔄 [FAVORITES] Starting sync...")

            // 🔥 ПОЛУЧАЕМ ДАННЫЕ ИЗ SUPABASE
            val supabaseFavorites = favoritesRepository.getUserFavorites()

            // 🔥 ЕСЛИ ЕСТЬ ДАННЫЕ ИЗ SUPABASE - ОБНОВЛЯЕМ ЛОКАЛЬНЫЙ КЭШ
            if (supabaseFavorites.isNotEmpty()) {
                val supabaseIds = supabaseFavorites.map { favorite -> favorite.event_id }.toSet()
                val stringIds = supabaseIds.map { id -> id.toString() }.toSet()

                sharedPreferences.edit()
                    .putStringSet(getUserIdKey(), stringIds)
                    .apply()

                println("✅ [FAVORITES] Sync completed: ${supabaseIds.size} favorites from Supabase")
            } else {
                // 🔥 ЕСЛИ SUPABASE ПУСТОЙ, ИСПОЛЬЗУЕМ ТОЛЬКО ЛОКАЛЬНЫЙ КЭШ
                println("🔄 [FAVORITES] No data from Supabase, using local cache only")
            }

        } catch (e: Exception) {
            println("❌ [FAVORITES] Sync failed: ${e.message}")
            // 🔥 ПРИ ОШИБКЕ ПРОДОЛЖАЕМ РАБОТУ С ЛОКАЛЬНЫМ КЭШЕМ
        }
    }

    // 🔥 ВСПОМОГАТЕЛЬНЫЙ МЕТОД: Показ уведомлений
    private fun showToast(message: String) {
        CoroutineScope(Dispatchers.Main).launch {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    // 🔥 МЕТОД ДЛЯ ОЧИСТКИ ИЗБРАННОГО
    fun clearUserFavorites() {
        sharedPreferences.edit().remove(getUserIdKey()).apply()
        println("🗑️ [FAVORITES] Cleared user favorites from local storage")
    }
}