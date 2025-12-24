package com.example.bus2

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.bus2.api.EventTicket
import com.example.bus2.utils.TicketManager
import java.text.SimpleDateFormat
import java.util.*

class TicketsAdapter(
    private var tickets: List<EventTicket>,
    private val ticketManager: TicketManager,
    private val onTicketClick: (EventTicket) -> Unit
) : RecyclerView.Adapter<TicketsAdapter.TicketViewHolder>() {

    class TicketViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvEventTitle: TextView = itemView.findViewById(R.id.tvEventTitle)
        val tvEventDate: TextView = itemView.findViewById(R.id.tvEventDate)
        val tvVenue: TextView = itemView.findViewById(R.id.tvVenue)
        val tvSeats: TextView = itemView.findViewById(R.id.tvSeats)
        val tvPrice: TextView = itemView.findViewById(R.id.tvPrice)
        val tvQuantity: TextView = itemView.findViewById(R.id.tvQuantity)
        val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        val tvRefundInfo: TextView = itemView.findViewById(R.id.tvRefundInfo)
        val btnRefund: TextView = itemView.findViewById(R.id.btnRefund)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TicketViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_ticket, parent, false)
        return TicketViewHolder(view)
    }

    override fun onBindViewHolder(holder: TicketViewHolder, position: Int) {
        val ticket = tickets[position]

        // Основная информация о билете
        holder.tvEventTitle.text = ticket.eventTitle
        holder.tvEventDate.text = "📅 ${formatDate(ticket.eventDate)} 🕒 ${ticket.eventTime}"
        holder.tvVenue.text = "📍 ${ticket.venue}"
        holder.tvSeats.text = "💺 Места: ${ticket.seats.joinToString(", ")}"
        holder.tvPrice.text = "💰 ${ticket.totalPrice.toInt()} руб."
        holder.tvQuantity.text = "👥 Количество: ${ticket.quantity}"

        // Определяем статус билета
        val (statusText, statusColor) = when {
            ticket.isEventPassed() -> {
                "✅ Завершено" to "#2E7D32" // Зеленый
            }
            ticket.isEventOngoing() -> {
                "🟡 Идет сейчас" to "#FF9800" // Оранжевый
            }
            else -> {
                "🔵 Скоро начнется" to "#2196F3" // Синий
            }
        }

        holder.tvStatus.text = statusText
        holder.tvStatus.setTextColor(Color.parseColor(statusColor))

        // Настройка кнопки возврата и информации
        if (ticket.isActive()) {
            // Для активных билетов показываем возможность возврата
            val canRefund = ticketManager.canRefundTicket(ticket)
            val refundAmount = ticketManager.getRefundAmount(ticket)

            if (canRefund) {
                holder.tvRefundInfo.text = "💸 Возврат: ${refundAmount.toInt()} руб."
                holder.tvRefundInfo.setTextColor(Color.parseColor("#2E7D32"))
                holder.btnRefund.text = "🔄 Вернуть билет"
                holder.btnRefund.setBackgroundColor(Color.parseColor("#FF4444"))
                holder.btnRefund.visibility = View.VISIBLE
            } else {
                holder.tvRefundInfo.text = "❌ Возврат невозможен (менее 24 часов)"
                holder.tvRefundInfo.setTextColor(Color.parseColor("#757575"))
                holder.btnRefund.visibility = View.GONE
            }
        } else {
            // Для прошедших билетов скрываем кнопку возврата
            holder.tvRefundInfo.text = "🎉 Мероприятие завершено"
            holder.tvRefundInfo.setTextColor(Color.parseColor("#2E7D32"))
            holder.btnRefund.visibility = View.GONE
        }

        // Обработчик клика на кнопку возврата
        holder.btnRefund.setOnClickListener {
            onTicketClick(ticket)
        }

        // Обработчик клика на весь элемент (для прошедших билетов)
        holder.itemView.setOnClickListener {
            if (ticket.isEventPassed()) {
                onTicketClick(ticket)
            }
        }
    }

    override fun getItemCount(): Int = tickets.size

    fun updateTickets(newTickets: List<EventTicket>) {
        tickets = newTickets
        notifyDataSetChanged()
    }

    private fun formatDate(dateString: String): String {
        return try {
            val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val outputFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
            val date = inputFormat.parse(dateString)
            outputFormat.format(date ?: Date())
        } catch (e: Exception) {
            dateString
        }
    }
}