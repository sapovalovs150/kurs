package com.example.bus2

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.example.bus2.api.Event
import com.example.bus2.utils.FavoriteManager
import com.example.bus2.utils.AuthManager

class EventCardAdapter(
    private var events: List<Event>,
    private val onBookClick: (Event) -> Unit,
    private val onFavoriteClick: (Event, Boolean) -> Unit,
    private val isFavoriteCheck: (Event) -> Boolean = { false }
) : RecyclerView.Adapter<EventCardAdapter.EventCardViewHolder>() {

    private val favoriteEvents = mutableSetOf<Int>()
    private lateinit var context: Context
    private lateinit var favoriteManager: FavoriteManager
    private lateinit var authManager: AuthManager

    class EventCardViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvEventEmoji: TextView = itemView.findViewById(R.id.tvEventEmoji)
        val tvEventTitle: TextView = itemView.findViewById(R.id.tvEventTitle)
        val tvEventDate: TextView = itemView.findViewById(R.id.tvEventDate)
        val tvEventPrice: TextView = itemView.findViewById(R.id.tvEventPrice)
        val btnBookEvent: Button = itemView.findViewById(R.id.btnBookEvent)
        val tvFavorite: TextView = itemView.findViewById(R.id.tvFavorite)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EventCardViewHolder {
        context = parent.context
        favoriteManager = FavoriteManager(context)
        authManager = AuthManager(context)
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_event_card, parent, false)
        return EventCardViewHolder(view)
    }

    override fun onBindViewHolder(holder: EventCardViewHolder, position: Int) {
        val event = events[position]

        // Устанавливаем emoji в зависимости от категории
        val emoji = when (event.category) {
            "Музыка" -> "🎵"
            "Спорт" -> "⚽"
            "Кино" -> "🎬"
            "Театр" -> "🎭"
            "Стендап" -> "🎤"
            "Детям" -> "🧸"
            "Выставки" -> "🖼️"
            else -> "🎯"
        }

        holder.tvEventEmoji.text = emoji
        holder.tvEventTitle.text = event.title
        holder.tvEventDate.text = event.eventDate
        holder.tvEventPrice.text = "${event.price.toInt()} руб."

        // 🔥 ОБНОВЛЕННАЯ ЛОГИКА: Проверяем избранное через FavoriteManager
        val isFavorite = isFavoriteCheck(event) || favoriteEvents.contains(event.eventId)
        holder.tvFavorite.text = if (isFavorite) "❤️" else "🤍"

        // 🔥 ИСПРАВЛЕННЫЙ ОБРАБОТЧИК: Защита от двойного нажатия
        holder.tvFavorite.setOnClickListener {
            println("❤️ [FAVORITES] Favorite clicked for event: ${event.eventId}")

            // 🔥 ЗАПРЕТ ДВОЙНОГО НАЖАТИЯ
            if (holder.tvFavorite.isClickable) {
                holder.tvFavorite.isClickable = false

                if (!isUserLoggedIn()) {
                    showLoginRequiredForFavorites()
                    holder.tvFavorite.isClickable = true
                    return@setOnClickListener
                }

                val newFavoriteState = !isFavorite
                if (newFavoriteState) {
                    favoriteEvents.add(event.eventId)
                    holder.tvFavorite.text = "❤️"
                    // 🔥 СОХРАНЯЕМ В SUPABASE
                    favoriteManager.addToFavorites(event.eventId)
                    Toast.makeText(context, "Добавлено в избранное", Toast.LENGTH_SHORT).show()
                } else {
                    favoriteEvents.remove(event.eventId)
                    holder.tvFavorite.text = "🤍"
                    // 🔥 УДАЛЯЕМ ИЗ SUPABASE
                    favoriteManager.removeFromFavorites(event.eventId)
                    Toast.makeText(context, "Удалено из избранного", Toast.LENGTH_SHORT).show()
                }
                onFavoriteClick(event, newFavoriteState)

                // 🔥 ВОССТАНАВЛИВАЕМ КЛИКАБЕЛЬНОСТЬ ЧЕРЕЗ 1 СЕКУНДУ
                holder.tvFavorite.postDelayed({
                    holder.tvFavorite.isClickable = true
                }, 1000)
            }
        }

        // Обработчик покупки
        holder.btnBookEvent.setOnClickListener {
            onBookClick(event)
        }

        holder.itemView.setOnClickListener {
            onBookClick(event)
        }
    }

    override fun getItemCount(): Int = events.size

    fun updateEvents(newEvents: List<Event>) {
        events = newEvents
        notifyDataSetChanged()
    }

    // 🔥 ПРОВЕРКА АВТОРИЗАЦИИ - используем AuthManager
    private fun isUserLoggedIn(): Boolean {
        return authManager.isUserLoggedInLegacy()
    }

    private fun showLoginRequiredForFavorites() {
        Toast.makeText(context, "Войдите в аккаунт, чтобы добавлять в избранное", Toast.LENGTH_LONG).show()
    }

    // 🔥 ДОПОЛНИТЕЛЬНЫЙ МЕТОД ДЛЯ ОБНОВЛЕНИЯ СОСТОЯНИЯ ИЗБРАННОГО
    fun updateFavoriteStatus(eventId: Int, isFavorite: Boolean) {
        if (isFavorite) {
            favoriteEvents.add(eventId)
        } else {
            favoriteEvents.remove(eventId)
        }
        notifyDataSetChanged()
    }

    // 🔥 МЕТОД ДЛЯ СИНХРОНИЗАЦИИ ИЗБРАННОГО
    fun syncFavorites(favoriteEventIds: Set<Int>) {
        favoriteEvents.clear()
        favoriteEvents.addAll(favoriteEventIds)
        notifyDataSetChanged()
    }
}