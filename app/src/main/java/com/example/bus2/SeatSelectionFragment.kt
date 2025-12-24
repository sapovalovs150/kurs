package com.example.bus2

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

class SeatSelectionFragment : Fragment() {

    private lateinit var rvSeats: RecyclerView
    private lateinit var tvSelectedSeats: TextView
    private lateinit var btnContinue: Button
    private lateinit var btnSeatBack: Button
    private lateinit var tvEventInfo: TextView

    private val selectedSeats = mutableSetOf<String>()
    private var eventTitle: String = ""
    private var eventDate: String = ""
    private var eventTime: String = "19:00" // НОВОЕ: Время мероприятия
    private var eventPrice: Double = 0.0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_seat_selection, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Получаем данные из аргументов
        eventTitle = arguments?.getString("eventTitle") ?: "Мероприятие"
        eventDate = arguments?.getString("eventDate") ?: "Дата"
        eventTime = arguments?.getString("eventTime") ?: "19:00" // НОВОЕ: Получаем время
        eventPrice = arguments?.getDouble("eventPrice") ?: 0.0

        initViews(view)
        setupSeats()
        updateEventInfo()
        setupClickListeners()
    }

    private fun initViews(view: View) {
        rvSeats = view.findViewById(R.id.rvSeats)
        tvSelectedSeats = view.findViewById(R.id.tvSelectedSeats)
        btnContinue = view.findViewById(R.id.btnContinue)
        btnSeatBack = view.findViewById(R.id.btnSeatBack)
        tvEventInfo = view.findViewById(R.id.tvEventInfo)
    }

    private fun setupClickListeners() {
        btnContinue.setOnClickListener {
            proceedToPayment()
        }

        btnSeatBack.setOnClickListener {
            // Возврат на предыдущий экран
            parentFragmentManager.popBackStack()
        }
    }

    private fun setupSeats() {
        val seats = generateSeats(5, 5) // 5x5 сетка
        val layoutManager = GridLayoutManager(requireContext(), 5)
        rvSeats.layoutManager = layoutManager
        rvSeats.adapter = SeatAdapter(seats) { seat, isSelected ->
            onSeatSelected(seat, isSelected)
        }
    }

    private fun generateSeats(rows: Int, cols: Int): List<String> {
        val seats = mutableListOf<String>()
        for (row in 0 until rows) {
            for (col in 0 until cols) {
                val rowChar = 'A' + row
                seats.add("$rowChar${col + 1}")
            }
        }
        return seats
    }

    private fun onSeatSelected(seat: String, isSelected: Boolean) {
        if (isSelected) {
            selectedSeats.add(seat)
        } else {
            selectedSeats.remove(seat)
        }
        updateSelectedSeatsInfo()
    }

    private fun updateSelectedSeatsInfo() {
        val count = selectedSeats.size
        tvSelectedSeats.text = "Выбрано мест: $count\nМеста: ${selectedSeats.sorted().joinToString(", ")}"
        btnContinue.isEnabled = count > 0
    }

    private fun updateEventInfo() {
        tvEventInfo.text = "Мероприятие: $eventTitle\nДата: $eventDate\nВремя: $eventTime" // НОВОЕ: Добавлено время
    }

    private fun proceedToPayment() {
        val totalPrice = eventPrice * selectedSeats.size

        // Используем метод из MainActivity с передачей времени
        (requireActivity() as? MainActivity)?.showPayment(
            eventTitle,
            eventDate,
            eventTime, // НОВОЕ: Передаем время
            ArrayList(selectedSeats.sorted()),
            totalPrice
        )
    }
}

class SeatAdapter(
    private val seats: List<String>,
    private val onSeatClick: (String, Boolean) -> Unit
) : RecyclerView.Adapter<SeatAdapter.SeatViewHolder>() {

    private val selectedSeats = mutableSetOf<String>()

    class SeatViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvSeat: TextView = itemView.findViewById(R.id.tvSeat)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SeatViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_seat, parent, false)
        return SeatViewHolder(view)
    }

    override fun onBindViewHolder(holder: SeatViewHolder, position: Int) {
        val seat = seats[position]
        val isSelected = selectedSeats.contains(seat)

        holder.tvSeat.text = seat
        holder.tvSeat.isSelected = isSelected

        holder.itemView.setOnClickListener {
            val newSelectedState = !isSelected
            if (newSelectedState) {
                selectedSeats.add(seat)
            } else {
                selectedSeats.remove(seat)
            }
            holder.tvSeat.isSelected = newSelectedState
            onSeatClick(seat, newSelectedState)
        }
    }

    override fun getItemCount(): Int = seats.size
}