package com.example.bus2.utils

import android.content.Context
import android.content.SharedPreferences
import com.example.bus2.api.*
import com.example.bus2.supabase.AuthRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import org.json.JSONArray

class AuthManager(private val context: Context) {

    private val sharedPreferences: SharedPreferences =
        context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)

    private val authRepository = AuthRepository(context)

    // 🔥 Добавляем CoroutineScope для фоновых операций
    private val scope = CoroutineScope(Dispatchers.IO)

    companion object {
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USER_PHONE = "user_phone"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_APP_LANGUAGE = "app_language"
        private const val KEY_APP_THEME = "app_theme"
        private const val KEY_NOTIFICATION_TIME = "notification_time"
        private const val KEY_USER_FULL_NAME = "user_full_name"
        private const val KEY_USER_BONUS_POINTS = "user_bonus_points"
        private const val KEY_SUPABASE_USER_ID = "supabase_user_id"
        private const val KEY_USED_PROMO_CODES = "used_promo_codes"
        private const val KEY_LAST_SYNC_TIMESTAMP = "last_sync_timestamp"  // Добавляем константу времени синхронизации
    }

    // 🔥 КОНФИГУРАЦИЯ ДОСТУПНЫХ ПРОМОКОДОВ
    private val availablePromoCodes = mapOf(
        "WELCOME100" to 100,
        "SUMMER200" to 200,
        "EVENT300" to 300,
        "TEST500" to 500,
        "12345" to 100
    )

    // 🔥 МЕТОДЫ ДЛЯ РАБОТЫ С ПРОМОКОДАМИ

    fun isValidPromoCode(promoCode: String): Boolean {
        return availablePromoCodes.containsKey(promoCode.uppercase())
    }

    fun getBonusAmount(promoCode: String): Int {
        return availablePromoCodes[promoCode.uppercase()] ?: 0
    }

    fun saveUsedPromoCode(userId: String, promoCode: String) {
        val usedCodes = getUsedPromoCodes(userId).toMutableSet()
        usedCodes.add(promoCode.uppercase())
        sharedPreferences.edit()
            .putStringSet("$KEY_USED_PROMO_CODES$userId", usedCodes)
            .apply()
        println("✅ [PROMO] Promo code saved as used: $promoCode for user: $userId")
    }

    fun isPromoCodeUsed(userId: String, promoCode: String): Boolean {
        return getUsedPromoCodes(userId).contains(promoCode.uppercase())
    }

    fun getUsedPromoCodes(userId: String): Set<String> {
        return sharedPreferences.getStringSet("$KEY_USED_PROMO_CODES$userId", emptySet()) ?: emptySet()
    }

    // 🔥 ОСНОВНОЙ МЕТОД ПРИМЕНЕНИЯ ПРОМОКОДА
    suspend fun applyPromoCode(promoCode: String): PromoCodeResult {
        return withContext(Dispatchers.IO) {
            try {
                println("🎁 [PROMO] Applying promo code: $promoCode")

                // 1. Проверка валидности промокода
                if (!isValidPromoCode(promoCode)) {
                    return@withContext PromoCodeResult(
                        success = false,
                        errorMessage = "Неверный промокод",
                        bonusAmount = 0
                    )
                }

                val userId = getSupabaseUserId() ?: getUserId()

                // 2. Проверка использования промокода
                if (isPromoCodeUsed(userId, promoCode)) {
                    return@withContext PromoCodeResult(
                        success = false,
                        errorMessage = "Этот промокод уже использован",
                        bonusAmount = 0
                    )
                }

                // 3. Получение количества бонусов
                val bonusAmount = getBonusAmount(promoCode)
                val currentBonusPoints = getBonusPoints()
                val newBonusPoints = currentBonusPoints + bonusAmount

                println("🎁 [PROMO] Current: $currentBonusPoints, Adding: $bonusAmount, New: $newBonusPoints")

                // 4. Обновление в Supabase (если есть подключение)
                val supabaseUserId = getSupabaseUserId()
                var supabaseSuccess = false

                if (!supabaseUserId.isNullOrEmpty()) {
                    supabaseSuccess = updateBonusesDirect(supabaseUserId, newBonusPoints)
                    if (supabaseSuccess) {
                        println("✅ [PROMO] Bonuses updated in Supabase")
                    } else {
                        println("⚠️ [PROMO] Failed to update Supabase, using local storage")
                    }
                }

                // 5. Сохранение локально в любом случае
                saveBonusPoints(newBonusPoints)
                saveUsedPromoCode(userId, promoCode)

                println("✅ [PROMO] Promo code applied successfully: +$bonusAmount points")

                return@withContext PromoCodeResult(
                    success = true,
                    bonusAmount = bonusAmount,
                    newTotal = newBonusPoints,
                    usedSupabase = supabaseSuccess
                )

            } catch (e: Exception) {
                println("❌ [PROMO] Error applying promo code: ${e.message}")
                e.printStackTrace()
                return@withContext PromoCodeResult(
                    success = false,
                    errorMessage = "Ошибка применения промокода",
                    bonusAmount = 0
                )
            }
        }
    }

    // 🔥 ПРЯМОЙ HTTP МЕТОД ДЛЯ ОБНОВЛЕНИЯ БОНУСОВ
    private suspend fun updateBonusesDirect(userId: String, newBonusPoints: Int): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                println("🎯 [UPDATE] Updating bonuses via direct HTTP: eq.$userId")

                val client = OkHttpClient()

                val url = "https://zurfcsdkuigchuqdqxrj.supabase.co/rest/v1/profiles?id=eq.$userId"

                val json = """
                    {
                        "bonus_points": $newBonusPoints
                    }
                """.trimIndent()

                val request = Request.Builder()
                    .url(url)
                    .patch(RequestBody.create("application/json".toMediaType(), json))
                    .addHeader("apikey", "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Inp1cmZjc2RrdWlnY2h1cWRxeHJqIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjM1OTcxMDQsImV4cCI6MjA3OTE3MzEwNH0.OawiJUKUMuqJtywJE009ZiHnrehyXbRPybPDsXFHS4o")
                    .addHeader("Authorization", "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Inp1cmZjc2RrdWlnY2h1cWRxeHJqIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjM1OTcxMDQsImV4cCI6MjA3OTE3MzEwNH0.OawiJUKUMuqJtywJE009ZiHnrehyXbRPybPDsXFHS4o")
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Prefer", "return=representation")
                    .build()

                val response = client.newCall(request).execute()
                val success = response.isSuccessful

                println("📊 [UPDATE] Response code: ${response.code}")
                if (success) {
                    println("✅ [UPDATE] Update successful")
                } else {
                    println("❌ [UPDATE] Update failed: ${response.body?.string()}")
                }

                success
            } catch (e: Exception) {
                println("❌ [UPDATE] Exception: ${e.message}")
                e.printStackTrace()
                false
            }
        }
    }

    // 🔥 УЛУЧШЕННЫЙ МЕТОД ДЛЯ ПОЛУЧЕНИЯ БОНУСОВ ИЗ SUPABASE
    suspend fun getBonusesFromSupabase(userId: String): Int {
        return withContext(Dispatchers.IO) {
            try {
                println("🔐 [GET] Getting bonuses from Supabase for user: eq.$userId")

                val client = OkHttpClient()
                val url = "https://zurfcsdkuigchuqdqxrj.supabase.co/rest/v1/profiles?id=eq.$userId&select=bonus_points"

                val request = Request.Builder()
                    .url(url)
                    .get()
                    .addHeader("apikey", "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Inp1cmZjc2RrdWlnY2h1cWRxeHJqIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjM1OTcxMDQsImV4cCI6MjA3OTE3MzEwNH0.OawiJUKUMuqJtywJE009ZiHnrehyXbRPybPDsXFHS4o")
                    .addHeader("Authorization", "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Inp1cmZjc2RrdWlnY2h1cWRxeHJqIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjM1OTcxMDQsImV4cCI6MjA3OTE3MzEwNH0.OawiJUKUMuqJtywJE009ZiHnrehyXbRPybPDsXFHS4o")
                    .addHeader("Content-Type", "application/json")
                    .build()

                val response = client.newCall(request).execute()

                if (response.isSuccessful) {
                    val responseBody = response.body?.string()
                    println("📊 [GET] Raw response: $responseBody")

                    if (responseBody != null && responseBody.isNotEmpty()) {
                        // Пробуем разные способы парсинга
                        try {
                            // Способ 1: Ищем в JSON
                            val regex = "\"bonus_points\"\\s*:\\s*(\\d+)".toRegex()
                            val match = regex.find(responseBody)
                            if (match != null) {
                                val bonuses = match.groupValues[1].toInt()
                                println("✅ [GET] Bonuses found via regex: $bonuses")
                                return@withContext bonuses
                            }

                            // Способ 2: Парсим как JSONArray
                            val jsonArray = JSONArray(responseBody)
                            if (jsonArray.length() > 0) {
                                val firstObject = jsonArray.getJSONObject(0)
                                val bonuses = firstObject.optInt("bonus_points", 0)
                                println("✅ [GET] Bonuses found via JSONArray: $bonuses")
                                return@withContext bonuses
                            }
                        } catch (e: Exception) {
                            println("⚠️ [GET] JSON parsing error: ${e.message}")
                        }
                    }

                    println("⚠️ [GET] Bonus points not found in response")
                    return@withContext 0
                } else {
                    val error = response.body?.string()
                    println("❌ [GET] Failed to get bonuses. Code: ${response.code}, Error: $error")
                    return@withContext 0
                }
            } catch (e: Exception) {
                println("❌ [GET] Error getting bonuses: ${e.message}")
                e.printStackTrace()
                return@withContext 0
            }
        }
    }

    // 🔥 ОБНОВЛЕННЫЙ МЕТОД СИНХРОНИЗАЦИИ БОНУСОВ
    suspend fun syncBonusesWithSupabase(userId: String) {
        try {
            println("🔄 [SYNC] Starting bonuses sync for user: $userId")

            // 1. Получаем бонусы из Supabase
            val supabaseBonuses = getBonusesFromSupabase(userId)
            val localBonuses = getBonusPoints()

            println("🔄 [SYNC] Local: $localBonuses, Supabase: $supabaseBonuses")

            // 2. Проверяем, нужна ли синхронизация
            if (supabaseBonuses != localBonuses) {
                // 🔥 ВАЖНО: Используем данные из Supabase как основу
                println("🔄 [SYNC] Syncing bonuses: $localBonuses → $supabaseBonuses")
                saveBonusPoints(supabaseBonuses)

                // Сохраняем время последней синхронизации
                sharedPreferences.edit()
                    .putLong("${KEY_LAST_SYNC_TIMESTAMP}_$userId", System.currentTimeMillis())
                    .apply()

                println("✅ [SYNC] Bonuses synced from Supabase: $supabaseBonuses")
            } else {
                println("✅ [SYNC] Bonuses are already in sync: $localBonuses")
            }

        } catch (e: Exception) {
            println("❌ [SYNC] Error syncing bonuses: ${e.message}")
            e.printStackTrace()
        }
    }

    // 🔥 МЕТОД ДЛЯ ПРОВЕРКИ, НУЖНА ЛИ СИНХРОНИЗАЦИЯ
    fun shouldSyncBonuses(userId: String): Boolean {
        val lastSyncTime = sharedPreferences.getLong("${KEY_LAST_SYNC_TIMESTAMP}_$userId", 0)
        val currentTime = System.currentTimeMillis()
        val fiveMinutes = 5 * 60 * 1000 // 5 минут в миллисекундах

        // Синхронизируем если:
        // 1. Никогда не синхронизировали (lastSyncTime == 0)
        // 2. Прошло больше 5 минут с последней синхронизации
        return lastSyncTime == 0L || (currentTime - lastSyncTime) > fiveMinutes
    }

    // 🔥 МЕТОД ДЛЯ АВТОМАТИЧЕСКОЙ СИНХРОНИЗАЦИИ ПРИ ВХОДЕ/СТАРТЕ
    suspend fun autoSyncBonusesIfNeeded() {
        val supabaseUserId = getSupabaseUserId()
        if (!supabaseUserId.isNullOrEmpty()) {
            if (shouldSyncBonuses(supabaseUserId)) {
                println("🔄 [AUTO-SYNC] Auto-syncing bonuses for user: $supabaseUserId")
                syncBonusesWithSupabase(supabaseUserId)
            } else {
                println("ℹ️ [AUTO-SYNC] No sync needed yet for user: $supabaseUserId")
            }
        } else {
            println("ℹ️ [AUTO-SYNC] No Supabase user ID, skipping auto-sync")
        }
    }

    // 🔥 НОВЫЙ МЕТОД: СИНХРОНИЗАЦИЯ ПРОФИЛЯ С SUPABASE
    suspend fun updateProfileInSupabase(
        userId: String,
        fullName: String,
        phone: String,
        email: String
    ): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                println("🔐 [PROFILE] Updating profile in Supabase: eq.$userId")

                val client = OkHttpClient()
                val url = "https://zurfcsdkuigchuqdqxrj.supabase.co/rest/v1/profiles?id=eq.$userId"

                val json = """
                    {
                        "full_name": "$fullName",
                        "phone": "$phone",
                        "email": "$email"
                    }
                """.trimIndent()

                val request = Request.Builder()
                    .url(url)
                    .patch(RequestBody.create("application/json".toMediaType(), json))
                    .addHeader("apikey", "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Inp1cmZjc2RrdWlnY2h1cWRxeHJqIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjM1OTcxMDQsImV4cCI6MjA3OTE3MzEwNH0.OawiJUKUMuqJtywJE009ZiHnrehyXbRPybPDsXFHS4o")
                    .addHeader("Authorization", "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Inp1cmZjc2RrdWlnY2h1cWRxeHJqIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjM1OTcxMDQsImV4cCI6MjA3OTE3MzEwNH0.OawiJUKUMuqJtywJE009ZiHnrehyXbRPybPDsXFHS4o")
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Prefer", "return=representation")
                    .build()

                val response = client.newCall(request).execute()
                val success = response.isSuccessful

                println("📊 [PROFILE] Update response code: ${response.code}")
                success
            } catch (e: Exception) {
                println("❌ [PROFILE] Error updating profile: ${e.message}")
                false
            }
        }
    }

    // 🔥 НОВЫЙ МЕТОД: СОХРАНЕНИЕ ПРОФИЛЯ С СИНХРОНИЗАЦИЕЙ
    suspend fun saveUserProfileWithSync(
        fullName: String,
        phone: String,
        email: String
    ): ProfileSyncResult {
        return withContext(Dispatchers.IO) {
            try {
                println("🎯 [PROFILE SYNC] Starting profile sync: $fullName")

                // 1. Сохраняем локально
                saveUserProfile(fullName, phone, email)
                println("✅ [PROFILE SYNC] Saved locally")

                // 2. Синхронизируем с Supabase (если есть подключение)
                val supabaseUserId = getSupabaseUserId()
                var supabaseSuccess = false

                if (!supabaseUserId.isNullOrEmpty()) {
                    supabaseSuccess =
                        updateProfileInSupabase(supabaseUserId, fullName, phone, email)

                    if (supabaseSuccess) {
                        println("✅ [PROFILE SYNC] Successfully synced with Supabase")
                    } else {
                        println("⚠️ [PROFILE SYNC] Failed to sync with Supabase")
                    }
                } else {
                    println("⚠️ [PROFILE SYNC] No Supabase user ID, saving locally only")
                }

                return@withContext ProfileSyncResult(
                    success = true,
                    syncedWithSupabase = supabaseSuccess,
                    errorMessage = if (supabaseSuccess) null else "Не удалось синхронизировать с сервером"
                )

            } catch (e: Exception) {
                println("❌ [PROFILE SYNC] Error: ${e.message}")
                e.printStackTrace()
                return@withContext ProfileSyncResult(
                    success = false,
                    syncedWithSupabase = false,
                    errorMessage = "Ошибка сохранения профиля: ${e.message}"
                )
            }
        }
    }

    // 🔥 НОВЫЙ МЕТОД: ПОЛУЧЕНИЕ ПРОФИЛЯ ИЗ SUPABASE
    suspend fun getProfileFromSupabase(userId: String): ProfileData? {
        return withContext(Dispatchers.IO) {
            try {
                println("🔐 [PROFILE] Getting profile from Supabase for user: eq.$userId")

                val client = OkHttpClient()
                val url = "https://zurfcsdkuigchuqdqxrj.supabase.co/rest/v1/profiles?id=eq.$userId&select=full_name,phone,email,bonus_points"

                val request = Request.Builder()
                    .url(url)
                    .get()
                    .addHeader("apikey", "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Inp1cmZjc2RrdWlnY2h1cWRxeHJqIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjM1OTcxMDQsImV4cCI6MjA3OTE3MzEwNH0.OawiJUKUMuqJtywJE009ZiHnrehyXbRPybPDsXFHS4o")
                    .addHeader("Authorization", "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Inp1cmZjc2RrdWlnY2h1cWRxeHJqIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjM1OTcxMDQsImV4cCI6MjA3OTE3MzEwNH0.OawiJUKUMuqJtywJE009ZiHnrehyXbRPybPDsXFHS4o")
                    .addHeader("Content-Type", "application/json")
                    .build()

                val response = client.newCall(request).execute()

                if (response.isSuccessful) {
                    val responseBody = response.body?.string()
                    println("📊 [PROFILE] Raw profile response: $responseBody")

                    if (responseBody != null && responseBody.contains("full_name")) {
                        // Используем улучшенный парсинг
                        try {
                            val jsonArray = JSONArray(responseBody)
                            if (jsonArray.length() > 0) {
                                val firstObject = jsonArray.getJSONObject(0)
                                val fullName = firstObject.optString("full_name", "")
                                val phone = firstObject.optString("phone", "")
                                val email = firstObject.optString("email", "")
                                val bonusPoints = firstObject.optInt("bonus_points", 0)

                                println("✅ [PROFILE] Retrieved from Supabase: $fullName, $phone, $email, $bonusPoints")

                                return@withContext ProfileData(
                                    fullName = fullName,
                                    phone = phone,
                                    email = email,
                                    bonusPoints = bonusPoints
                                )
                            }
                        } catch (e: Exception) {
                            // Fallback на regex парсинг
                            val fullNameRegex = "\"full_name\":\"([^\"]+)\"".toRegex()
                            val phoneRegex = "\"phone\":\"([^\"]+)\"".toRegex()
                            val emailRegex = "\"email\":\"([^\"]+)\"".toRegex()
                            val bonusRegex = "\"bonus_points\":(\\d+)".toRegex()

                            val fullName = fullNameRegex.find(responseBody)?.groupValues?.get(1) ?: ""
                            val phone = phoneRegex.find(responseBody)?.groupValues?.get(1) ?: ""
                            val email = emailRegex.find(responseBody)?.groupValues?.get(1) ?: ""
                            val bonusPoints = bonusRegex.find(responseBody)?.groupValues?.get(1)?.toIntOrNull() ?: 0

                            println("✅ [PROFILE] Retrieved from Supabase (regex fallback): $fullName, $phone, $email, $bonusPoints")

                            return@withContext ProfileData(
                                fullName = fullName,
                                phone = phone,
                                email = email,
                                bonusPoints = bonusPoints
                            )
                        }
                    }
                }

                println("❌ [PROFILE] Failed to get profile. Code: ${response.code}")
                return@withContext null

            } catch (e: Exception) {
                println("❌ [PROFILE] Error getting profile: ${e.message}")
                e.printStackTrace()
                return@withContext null
            }
        }
    }

    // 🔥 ОСТАЛЬНЫЕ МЕТОДЫ

    fun getSupabaseUserId(): String? {
        return sharedPreferences.getString(KEY_SUPABASE_USER_ID, null)
    }

    fun saveSupabaseUserId(userId: String) {
        sharedPreferences.edit().putString(KEY_SUPABASE_USER_ID, userId).apply()
        println("🔐 [AUTH] Supabase user ID saved: $userId")
    }

    fun getUserId(): String {
        val storedId = sharedPreferences.getString(KEY_USER_ID, "")
        return if (storedId.isNullOrEmpty()) {
            val testId = "test_user_${System.currentTimeMillis()}"
            sharedPreferences.edit().putString(KEY_USER_ID, testId).apply()
            testId
        } else {
            storedId
        }
    }

    fun getUserIdInt(): Int {
        return try {
            getUserId().hashCode()
        } catch (e: Exception) {
            println("🔐 [AUTH] Error converting user ID to Int: ${e.message}")
            0
        }
    }

    suspend fun resetPassword(email: String): Boolean {
        println("🔐 [AUTH] Starting password reset for: $email")
        return authRepository.resetPassword(email)
    }

    suspend fun supabaseSignUp(
        email: String,
        password: String,
        fullName: String,
        phone: String
    ): AuthResponse {
        println("🔐 [AUTH] Starting Supabase sign up")
        val result = authRepository.signUp(email, password, fullName, phone)

        if (result.success && result.user != null) {
            saveUserSession(result.user!!)
            println("🔐 [AUTH] Sign up successful")

            // 🔥 СИНХРОНИЗИРУЕМ БОНУСЫ ПОСЛЕ РЕГИСТРАЦИИ (запускаем в фоне без ожидания)
            val userId = result.user!!.id.toString()
            scope.launch {
                syncBonusesWithSupabase(userId)
            }
        } else {
            println("🔐 [AUTH] Sign up failed: ${result.error}")
        }

        return result
    }

    suspend fun supabaseSignIn(email: String, password: String): AuthResponse {
        println("🔐 [AUTH] Starting Supabase sign in")
        val result = authRepository.signIn(email, password)

        if (result.success && result.user != null) {
            saveUserSession(result.user!!)
            println("🔐 [AUTH] Sign in successful")

            // 🔥 СИНХРОНИЗИРУЕМ БОНУСЫ ПОСЛЕ ВХОДА (запускаем в фоне без ожидания)
            val userId = result.user!!.id.toString()
            scope.launch {
                syncBonusesWithSupabase(userId)
            }
        } else {
            println("🔐 [AUTH] Sign in failed: ${result.error}")
        }

        return result
    }

    suspend fun supabaseSignOut(): Boolean {
        println("🔐 [AUTH] Starting Supabase sign out")
        val success = authRepository.signOut()
        logoutWithClear()

        if (success) {
            println("🔐 [AUTH] Sign out successful")
        } else {
            println("🔐 [AUTH] Sign out failed, but local data cleared")
        }
        return success
    }

    suspend fun getSupabaseCurrentUser(): SupabaseUser? {
        println("🔐 [AUTH] Getting current Supabase user")
        return authRepository.getCurrentUser()
    }

    suspend fun supabaseResetPassword(email: String): Boolean {
        println("🔐 [AUTH] Resetting password for: $email")
        return authRepository.resetPassword(email)
    }

    fun getCurrentToken(): String? = authRepository.getCurrentToken()

    fun setCurrentToken(token: String?) {
        authRepository.setCurrentToken(token)
        println("🔐 [AUTH] Token set: ${token?.take(10)}...")
    }

    private fun saveUserSession(user: SupabaseUser) {
        println("🔐 [AUTH] Saving user to session: ${user.email}")

        val fullName = user.getDisplayName()
        val phone = user.getDisplayPhone()

        sharedPreferences.edit().apply {
            putString(KEY_USER_ID, user.id.toString())
            putString(KEY_USER_NAME, fullName)
            putString(KEY_USER_FULL_NAME, fullName)
            putString(KEY_USER_EMAIL, user.email ?: "")
            putString(KEY_USER_PHONE, phone)
            putBoolean(KEY_IS_LOGGED_IN, true)
            putString(KEY_SUPABASE_USER_ID, user.id.toString())
            apply()
        }

        println("🔐 [AUTH] User session saved successfully")
    }

    fun isLoggedIn(): Boolean {
        val hasLocalSession = sharedPreferences.getBoolean(KEY_IS_LOGGED_IN, false)
        val hasUserData = getUserEmail() != null

        println("🔐 [AUTH] Auth check - Local: $hasLocalSession, UserData: $hasUserData")
        return hasLocalSession && hasUserData
    }

    fun isUserLoggedInLegacy(): Boolean {
        val userId = sharedPreferences.getString(KEY_USER_ID, "")
        val isLoggedIn = sharedPreferences.getBoolean(KEY_IS_LOGGED_IN, false)

        println("🔐 [AUTH] Legacy auth check - UserID: '$userId', isLoggedIn: $isLoggedIn")
        return isLoggedIn && userId?.isNotEmpty() == true
    }

    fun getUserName(): String? = sharedPreferences.getString(KEY_USER_NAME, null)
    fun getUserEmail(): String? = sharedPreferences.getString(KEY_USER_EMAIL, null)
    fun getUserPhone(): String? = sharedPreferences.getString(KEY_USER_PHONE, null)

    fun logout() {
        println("🔐 [AUTH] Logging out")
        clearSessionData()
    }

    fun saveLanguageSetting(language: String) {
        sharedPreferences.edit().putString(KEY_APP_LANGUAGE, language).apply()
    }

    fun getLanguageSetting(): String? {
        return sharedPreferences.getString(KEY_APP_LANGUAGE, "ru")
    }

    fun saveThemeSetting(theme: String) {
        sharedPreferences.edit().putString(KEY_APP_THEME, theme).apply()
    }

    fun getThemeSetting(): String? {
        return sharedPreferences.getString(KEY_APP_THEME, "light")
    }

    fun saveNotificationTimeSetting(time: String) {
        sharedPreferences.edit().putString(KEY_NOTIFICATION_TIME, time).apply()
    }

    fun getNotificationTimeSetting(): String? {
        return sharedPreferences.getString(KEY_NOTIFICATION_TIME, null)
    }

    fun saveUserProfile(fullName: String, phone: String, email: String) {
        sharedPreferences.edit().apply {
            putString(KEY_USER_FULL_NAME, fullName)
            putString(KEY_USER_PHONE, phone)
            putString(KEY_USER_EMAIL, email)
            putString(KEY_USER_NAME, fullName)
            apply()
        }
    }

    fun getUserFullName(): String? {
        return sharedPreferences.getString(KEY_USER_FULL_NAME, null) ?: getUserName()
    }

    fun saveBonusPoints(points: Int) {
        sharedPreferences.edit().putInt(KEY_USER_BONUS_POINTS, points).apply()
    }

    fun getBonusPoints(): Int {
        return sharedPreferences.getInt(KEY_USER_BONUS_POINTS, 0)
    }

    fun getProfileData(): Map<String, String?> {
        return mapOf(
            "fullName" to getUserFullName(),
            "phone" to getUserPhone(),
            "email" to getUserEmail(),
            "bonusPoints" to getBonusPoints().toString(),
            "language" to getLanguageSetting(),
            "theme" to getThemeSetting(),
            "notificationTime" to getNotificationTimeSetting()
        )
    }

    fun clearAllSettings() {
        sharedPreferences.edit().apply {
            remove(KEY_APP_LANGUAGE)
            remove(KEY_APP_THEME)
            remove(KEY_NOTIFICATION_TIME)
            remove(KEY_USER_FULL_NAME)
            remove(KEY_USER_BONUS_POINTS)
            apply()
        }
    }

    fun clearUserData() {
        try {
            clearFavoriteData()
            clearAllSettings()
            println("✅ [AUTH] User data cleared successfully")
        } catch (e: Exception) {
            println("❌ [AUTH] Error clearing user data: ${e.message}")
        }
    }

    private fun clearFavoriteData() {
        try {
            val userId = getUserId()
            if (userId.isNotEmpty()) {
                val favoritesKey = "favorite_events_$userId"
                sharedPreferences.edit().remove(favoritesKey).apply()
                println("✅ [AUTH] Cleared favorites for user: $userId")
            }
        } catch (e: Exception) {
            println("❌ [AUTH] Error clearing favorites: ${e.message}")
        }
    }

    fun clearTicketData() {
        try {
            val userId = getUserId()
            if (userId.isNotEmpty()) {
                val ticketsKey = "user_tickets_$userId"
                sharedPreferences.edit().remove(ticketsKey).apply()
                println("✅ [AUTH] Cleared tickets for user: $userId")
            }
        } catch (e: Exception) {
            println("❌ [AUTH] Error clearing tickets: ${e.message}")
        }
    }

    fun logoutWithClear() {
        println("🔐 [AUTH] Full logout with data clearance")
        clearUserData()
        clearSessionData()
        clearAllSettings()
    }

    private fun clearSessionData() {
        sharedPreferences.edit().apply {
            remove(KEY_USER_ID)
            remove(KEY_USER_NAME)
            remove(KEY_USER_EMAIL)
            remove(KEY_USER_PHONE)
            remove(KEY_USER_FULL_NAME)
            remove(KEY_SUPABASE_USER_ID)
            putBoolean(KEY_IS_LOGGED_IN, false)
            apply()
        }
    }

    fun getAuthStatus(): Map<String, Any> {
        return mapOf(
            "isLoggedIn" to isLoggedIn(),
            "userEmail" to (getUserEmail() ?: "null"),
            "userName" to (getUserName() ?: "null"),
            "bonusPoints" to getBonusPoints(),
            "userId" to getUserId(),
            "userIdInt" to getUserIdInt(),
            "supabaseUserId" to (getSupabaseUserId() ?: "null")
        )
    }

    suspend fun checkSupabaseSessionActive(): Boolean {
        return try {
            val user = getSupabaseCurrentUser()
            user != null
        } catch (e: Exception) {
            println("🔐 [AUTH] Error checking Supabase session: ${e.message}")
            false
        }
    }

    fun getUserDataForDisplay(): Map<String, String> {
        return mapOf(
            "id" to getUserId(),
            "name" to (getUserFullName() ?: "Пользователь"),
            "email" to (getUserEmail() ?: "Не указан"),
            "phone" to (getUserPhone() ?: "Не указан"),
            "bonusPoints" to getBonusPoints().toString(),
            "supabaseUserId" to (getSupabaseUserId() ?: "Не указан")
        )
    }

    data class AuthStatus(
        val isLoggedIn: Boolean,
        val userId: String,
        val userIdInt: Int,
        val userEmail: String?,
        val userName: String?,
        val hasToken: Boolean,
        val supabaseUserId: String?
    )

    fun checkAuthStatus(): AuthStatus {
        return AuthStatus(
            isLoggedIn = isLoggedIn(),
            userId = getUserId(),
            userIdInt = getUserIdInt(),
            userEmail = getUserEmail(),
            userName = getUserName(),
            hasToken = authRepository.getCurrentToken() != null,
            supabaseUserId = getSupabaseUserId()
        )
    }

    suspend fun verifyBonusesSync(userId: String): Boolean {
        return try {
            val localBonuses = getBonusPoints()
            val supabaseBonuses = getBonusesFromSupabase(userId)

            val isSynced = localBonuses == supabaseBonuses
            println("🔐 [VERIFY] Bonuses sync verification: Local=$localBonuses, Supabase=$supabaseBonuses, Synced=$isSynced")

            if (!isSynced) {
                saveBonusPoints(supabaseBonuses)
                println("🔐 [VERIFY] Bonuses sync corrected to: $supabaseBonuses")
            }

            isSynced
        } catch (e: Exception) {
            println("❌ [VERIFY] Error verifying bonuses sync: ${e.message}")
            false
        }
    }

    fun getAuthDebugInfo(): String {
        return """
            🔐 AUTH DEBUG INFO:
            • isLoggedIn: ${isLoggedIn()}
            • isUserLoggedInLegacy: ${isUserLoggedInLegacy()}
            • User ID: ${getUserId()}
            • User Email: ${getUserEmail() ?: "null"}
            • User Name: ${getUserName() ?: "null"}
            • User Full Name: ${getUserFullName() ?: "null"}
            • User Phone: ${getUserPhone() ?: "null"}
            • Has Token: ${getCurrentToken() != null}
            • Bonus Points: ${getBonusPoints()}
            • Language: ${getLanguageSetting()}
            • Theme: ${getThemeSetting()}
            • Supabase User ID: ${getSupabaseUserId() ?: "null"}
            • Last Sync Time: ${sharedPreferences.getLong("${KEY_LAST_SYNC_TIMESTAMP}_${getSupabaseUserId()}", 0)}
        """.trimIndent()
    }
}

// 🔥 МОДЕЛЬ РЕЗУЛЬТАТА ПРИМЕНЕНИЯ ПРОМОКОДА
data class PromoCodeResult(
    val success: Boolean,
    val errorMessage: String? = null,
    val bonusAmount: Int = 0,
    val newTotal: Int = 0,
    val usedSupabase: Boolean = false
)

// 🔥 НОВАЯ МОДЕЛЬ: РЕЗУЛЬТАТ СИНХРОНИЗАЦИИ ПРОФИЛЯ
data class ProfileSyncResult(
    val success: Boolean,
    val syncedWithSupabase: Boolean,
    val errorMessage: String? = null
)

// 🔥 НОВАЯ МОДЕЛЬ: ДАННЫЕ ПРОФИЛЯ
data class ProfileData(
    val fullName: String,
    val phone: String,
    val email: String,
    val bonusPoints: Int
)