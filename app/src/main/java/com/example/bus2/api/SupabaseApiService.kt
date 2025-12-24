package com.example.bus2.api

import retrofit2.Response
import retrofit2.http.*

interface SupabaseApiService {

    // Events endpoints
    @GET("events")
    suspend fun getEvents(): Response<List<SupabaseEvent>>

    @GET("events")
    suspend fun searchEvents(
        @Query("title") title: String? = null,
        @Query("category") category: String? = null,
        @Query("date") date: String? = null,
        @Query("select") select: String = "*"
    ): Response<List<SupabaseEvent>>

    @GET("events")
    suspend fun getEventsByCategory(
        @Query("category") category: String,
        @Query("select") select: String = "*"
    ): Response<List<SupabaseEvent>>

    @GET("events")
    suspend fun getEventsByDate(
        @Query("date") date: String,
        @Query("select") select: String = "*"
    ): Response<List<SupabaseEvent>>

    @GET("events")
    suspend fun getEventsWithLimit(
        @Query("limit") limit: Int,
        @Query("select") select: String = "*"
    ): Response<List<SupabaseEvent>>

    @GET("events")
    suspend fun getEventById(
        @Query("id") id: Int,
        @Query("select") select: String = "*"
    ): Response<List<SupabaseEvent>>

    @PATCH("events")
    suspend fun updateEventSeats(
        @Query("id") id: Int,
        @Body updateData: Map<String, Any>
    ): Response<List<SupabaseEvent>>

    // 🔥 ИСПРАВЛЕННЫЕ Profiles endpoints
    @GET("profiles")
    suspend fun getProfile(
        @Query("id") eq: String, // 🔥 ИЗМЕНЕНО: принимает полное условие "eq.user-id"
        @Query("select") select: String = "*"
    ): Response<List<ProfileResponse>>

    @POST("profiles")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertProfile(
        @Body profile: Map<String, Any>
    ): Response<List<ProfileResponse>>

    // 🔥 ИСПРАВЛЕНО: Правильный формат для PATCH
    @PATCH("profiles")
    @Headers("Prefer: return=representation")
    suspend fun updateProfile(
        @Query("id") eq: String, // 🔥 ИЗМЕНЕНО: принимает полное условие "eq.user-id"
        @Body profile: Map<String, Any>
    ): Response<List<ProfileResponse>>

    // 🔥 АЛЬТЕРНАТИВНЫЙ ПРОСТОЙ МЕТОД
    @HTTP(method = "PATCH", path = "profiles", hasBody = true)
    @Headers("Prefer: return=representation")
    suspend fun simpleUpdateProfile(
        @Query("id") eq: String,
        @Body data: Map<String, Any>
    ): Response<List<ProfileResponse>>

    // Favorites endpoints
    @POST("favorites")
    @Headers("Prefer: return=minimal")
    suspend fun addToFavorites(
        @Body favorite: FavoriteCreateRequest
    ): Response<Unit>

    @GET("favorites")
    suspend fun getUserFavorites(
        @Query("user_id") userId: String,
        @Query("select") select: String = "id,user_id,event_id,created_at"
    ): Response<List<FavoriteResponse>>

    @GET("favorites")
    suspend fun checkIfFavorite(
        @Query("user_id") userId: String,
        @Query("event_id") eventId: Int
    ): Response<List<Favorite>>

    @DELETE("favorites")
    suspend fun removeFromFavorites(
        @Query("user_id") userId: String,
        @Query("event_id") eventId: Int
    ): Response<Unit>

    // Tickets endpoints
    @POST("tickets")
    @Headers("Prefer: return=minimal")
    suspend fun createTicket(
        @Body ticket: TicketCreateRequest
    ): Response<Unit>

    @GET("tickets")
    suspend fun getUserTickets(
        @Query("user_id") userId: String,
        @Query("select") select: String = "*"
    ): Response<List<TicketResponse>>

    @DELETE("tickets")
    suspend fun deleteTicket(
        @Query("id") ticketId: Int
    ): Response<Unit>
}