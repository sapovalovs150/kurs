package com.example.bus2

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.bus2.api.Event

class EventAdapter(
    private val events: List<Event>,
    private val userId: Int,
    private val ticketsCount: Int,
    private val onBookClick: (Event) -> Unit
) : RecyclerView.Adapter<EventAdapter.EventViewHolder>() {

    class EventViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvEvent: TextView = itemView.findViewById(R.id.tvTrip) // Используем существующий ID
        val btnBook: Button = itemView.findViewById(R.id.btnBookTrip) // Используем существующий ID
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EventViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_event, parent, false)
        return EventViewHolder(view)
    }

    override fun onBindViewHolder(holder: EventViewHolder, position: Int) {
        val event = events[position]

        // Форматируем текст мероприятия
        val eventText = """
            ${event.title}
            Категория: ${event.category}
            Место: ${event.venue}
            Дата: ${event.eventDate}
            Цена: ${event.price} руб.
            Доступно билетов: ${event.availableTickets}
        """.trimIndent()

        holder.tvEvent.text = eventText
        holder.btnBook.text = "Забронировать"

        holder.btnBook.setOnClickListener {
            onBookClick(event)
        }
    }

    override fun getItemCount(): Int {
        return events.size
    }
}