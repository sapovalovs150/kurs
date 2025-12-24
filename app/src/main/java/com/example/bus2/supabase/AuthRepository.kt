package com.example.bus2.supabase

import android.content.Context
import com.example.bus2.api.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response

class AuthRepository(private val context: Context) {

    private var currentAccessToken: String? = null

    // 🔥 ПРОСТОЙ МЕТОД РЕГИСТРАЦИИ
    suspend fun signUp(
        email: String,
        password: String,
        fullName: String,
        phone: String
    ): AuthResponse = withContext(Dispatchers.IO) {
        return@withContext try {
            println("🔐 [AUTH] Starting Supabase sign up for: $email")

            val request = SupabaseSignUpRequest(
                email = email,
                password = password,
                data = mapOf(
                    "full_name" to fullName,
                    "phone" to phone
                )
            )

            println("🔐 [AUTH] Sending sign up request...")
            val response = SupabaseAuthClient.authService.signUp(request)

            println("🔐 [AUTH] Sign up response code: ${response.code()}")

            if (response.isSuccessful) {
                val authResponse = response.body()
                println("🔐 [AUTH] Sign up successful")

                val session = authResponse?.session
                if (authResponse?.user != null && session != null) {
                    currentAccessToken = session.access_token
                    println("🔐 [AUTH] Token received: ${currentAccessToken?.take(10)}...")

                    // Создаем профиль
                    createUserProfile(authResponse.user.id.toString(), fullName, phone, email)
                    AuthResponse(success = true, user = authResponse.user)
                } else {
                    // Регистрация успешна, но нет сессии
                    println("🔐 [AUTH] User created but no session - login required")
                    createUserProfile(authResponse?.user?.id.toString() ?: "", fullName, phone, email)
                    AuthResponse(
                        success = false,
                        error = "Регистрация успешна! Пожалуйста, войдите в систему."
                    )
                }
            } else {
                val errorCode = response.code()
                val errorBody = response.errorBody()?.string() ?: "No error body"
                println("🔐 [AUTH] Sign up error $errorCode: $errorBody")

                val errorMessage = when {
                    errorCode == 429 -> "Слишком много запросов. Попробуйте позже"
                    errorCode == 400 -> {
                        when {
                            errorBody.contains("user_already_exists") || errorBody.contains("email_exists") ->
                                "Пользователь с таким email уже существует"
                            errorBody.contains("invalid_email") -> "Неверный формат email"
                            errorBody.contains("weak_password") -> "Пароль слишком слабый"
                            else -> "Ошибка регистрации"
                        }
                    }
                    errorCode == 422 -> "Неверный формат данных"
                    else -> "Ошибка сервера: $errorCode"
                }
                AuthResponse(success = false, error = errorMessage)
            }
        } catch (e: Exception) {
            println("🔐 [AUTH] Sign up exception: ${e.message}")
            AuthResponse(success = false, error = "Сетевая ошибка: ${e.message}")
        }
    }

    // 🔥 ПРОСТОЙ МЕТОД ВХОДА
    suspend fun signIn(email: String, password: String): AuthResponse = withContext(Dispatchers.IO) {
        return@withContext try {
            println("🔐 [AUTH] Starting Supabase sign in for: $email")

            val request = mapOf(
                "email" to email,
                "password" to password
            )

            println("🔐 [AUTH] Sending sign in request...")
            val response = SupabaseAuthClient.authService.signIn(request)

            println("🔐 [AUTH] Sign in response code: ${response.code()}")

            if (response.isSuccessful) {
                val authResponse = response.body()
                println("🔐 [AUTH] Sign in successful")

                val session = authResponse?.session
                if (authResponse?.user != null) {
                    currentAccessToken = session?.access_token
                    println("🔐 [AUTH] Token received: ${currentAccessToken?.take(10)}...")
                    AuthResponse(success = true, user = authResponse.user)
                } else {
                    AuthResponse(success = false, error = "Неверный ответ от сервера")
                }
            } else {
                val errorCode = response.code()
                val errorBody = response.errorBody()?.string() ?: "No error body"
                println("🔐 [AUTH] Sign in error $errorCode: $errorBody")

                val errorMessage = when {
                    errorCode == 400 -> {
                        when {
                            errorBody.contains("invalid_credentials") -> "Неверный email или пароль"
                            errorBody.contains("email_not_confirmed") -> "Email не подтвержден"
                            else -> "Ошибка запроса"
                        }
                    }
                    errorCode == 429 -> "Слишком много попыток. Попробуйте позже"
                    errorCode == 404 -> "Сервис недоступен. Проверьте подключение"
                    else -> "Ошибка сервера: $errorCode"
                }
                AuthResponse(success = false, error = errorMessage)
            }
        } catch (e: Exception) {
            println("🔐 [AUTH] Sign in exception: ${e.message}")
            AuthResponse(success = false, error = "Сетевая ошибка: ${e.message}")
        }
    }

    // 🔥 ПРОСТОЙ МЕТОД ВЫХОДА
    suspend fun signOut(): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            println("🔐 [AUTH] Starting sign out")

            val token = currentAccessToken
            if (token != null && !token.startsWith("demo_token_")) {
                val response = SupabaseAuthClient.authService.signOut("Bearer $token")
                println("🔐 [AUTH] Sign out response: ${response.code()}")
            }

            currentAccessToken = null
            println("🔐 [AUTH] Sign out completed")
            true
        } catch (e: Exception) {
            println("🔐 [AUTH] Sign out exception: ${e.message}")
            currentAccessToken = null
            true
        }
    }

    // 🔥 ПРОСТОЙ МЕТОД ПОЛУЧЕНИЯ ТЕКУЩЕГО ПОЛЬЗОВАТЕЛЯ
    suspend fun getCurrentUser(): SupabaseUser? = withContext(Dispatchers.IO) {
        return@withContext try {
            println("🔐 [AUTH] Getting current user from Supabase")

            val token = currentAccessToken ?: return@withContext null

            // Проверяем только реальные токены Supabase
            if (token.startsWith("demo_token_")) {
                println("🔐 [AUTH] Demo token detected - no real Supabase session")
                return@withContext null
            }

            val response = SupabaseAuthClient.authService.getCurrentUser("Bearer $token")

            if (response.isSuccessful) {
                val user = response.body()
                println("🔐 [AUTH] Supabase user found: ${user?.email}")
                user
            } else {
                println("🔐 [AUTH] Get current user failed: ${response.code()}")
                null
            }
        } catch (e: Exception) {
            println("🔐 [AUTH] Get current user exception: ${e.message}")
            null
        }
    }

    // 🔥 ПРОСТОЙ МЕТОД СБРОСА ПАРОЛЯ
    suspend fun resetPassword(email: String): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            println("🔐 [AUTH] Resetting password for: $email")

            val request = SupabaseResetPasswordRequest(email = email)
            val response = SupabaseAuthClient.authService.resetPassword(request)

            val success = response.isSuccessful
            println("🔐 [AUTH] Reset password success: $success")
            success
        } catch (e: Exception) {
            println("🔐 [AUTH] Reset password exception: ${e.message}")
            false
        }
    }

    // 🔥 ОБНОВЛЕННЫЙ МЕТОД СОЗДАНИЯ ПРОФИЛЯ
    private suspend fun createUserProfile(userId: String, fullName: String, phone: String, email: String) {
        try {
            if (userId.isBlank()) {
                println("🔐 [AUTH] Cannot create profile - empty user ID")
                return
            }

            println("🔐 [AUTH] Creating user profile for: $userId")

            val profileData = mapOf(
                "id" to userId,
                "full_name" to fullName,
                "phone" to phone,
                "email" to email,
                "bonus_points" to 0, // 🔥 ВАЖНО: Начинаем с 0 бонусов
                "created_at" to System.currentTimeMillis().toString()
            )

            val response = RetrofitClient.supabaseApiService.upsertProfile(profileData)

            if (response.isSuccessful) {
                println("✅ [AUTH] User profile created successfully with 0 bonuses")
            } else {
                println("❌ [AUTH] Failed to create user profile: ${response.code()}")
                val errorBody = response.errorBody()?.string()
                println("🔍 [AUTH] Error details: $errorBody")
            }
        } catch (e: Exception) {
            println("❌ [AUTH] Exception creating profile: ${e.message}")
        }
    }

    // 🔥 ПРОСТОЙ ТЕСТ ПОДКЛЮЧЕНИЯ
    suspend fun testConnection(): String = withContext(Dispatchers.IO) {
        return@withContext try {
            println("🔐 [TEST] Testing Supabase connection...")

            val user = getCurrentUser()
            if (user != null) {
                "✅ SUCCESS: Connected to Supabase, user: ${user.email}"
            } else {
                "⚠️ WARNING: No active Supabase session"
            }
        } catch (e: Exception) {
            "❌ ERROR: Connection failed - ${e.message}"
        }
    }

    // 🔥 ПРОСТЫЕ МЕТОДЫ ДЛЯ ТОКЕНОВ
    fun getCurrentToken(): String? = currentAccessToken

    fun setCurrentToken(token: String?) {
        currentAccessToken = token
        println("🔐 [AUTH] Token set: ${token?.take(10)}...")
    }
}