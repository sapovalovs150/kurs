package com.example.bus2.api

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    private const val SUPABASE_URL = "https://zurfcsdkuigchuqdqxrj.supabase.co"

    // 🔥 ПРАВИЛЬНЫЙ API КЛЮЧ - ИСПОЛЬЗУЕТСЯ ДЛЯ ВСЕХ ЗАПРОСОВ
    private const val SUPABASE_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Inp1cmZjc2RrdWlnY2h1cWRxeHJqIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjM1OTcxMDQsImV4cCI6MjA3OTE3MzEwNH0.OawiJUKUMuqJtywJE009ZiHnrehyXbRPybPDsXFHS4o"

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    // Интерцептор для добавления заголовков Supabase
    private val supabaseInterceptor = Interceptor { chain ->
        val originalRequest = chain.request()
        val newRequest = originalRequest.newBuilder()
            .addHeader("apikey", SUPABASE_KEY)
            .addHeader("Authorization", "Bearer $SUPABASE_KEY")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=representation")
            .build()
        chain.proceed(newRequest)
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(supabaseInterceptor)
        .addInterceptor(loggingInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    // 🔥 СЕРВИС ДЛЯ SUPABASE REST API
    val supabaseApiService: SupabaseApiService by lazy {
        Retrofit.Builder()
            .baseUrl("$SUPABASE_URL/rest/v1/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SupabaseApiService::class.java)
    }

    // 🔥 СЕРВИС ДЛЯ SUPABASE AUTH API
    val supabaseAuthService: SupabaseAuthApiService by lazy {
        Retrofit.Builder()
            .baseUrl("$SUPABASE_URL/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SupabaseAuthApiService::class.java)
    }

    // 🔥 СТАРЫЙ СЕРВИС (оставляем для совместимости)
    private const val BASE_URL = "http://192.168.0.111:4200/api/"

    val apiService: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}