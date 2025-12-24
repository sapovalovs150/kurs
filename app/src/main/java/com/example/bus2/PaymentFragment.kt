package com.example.bus2

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.bus2.api.EventTicket
import com.example.bus2.utils.AuthManager
import com.example.bus2.utils.NotificationManager
import com.example.bus2.utils.TicketManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import java.text.SimpleDateFormat
import java.util.*

class PaymentFragment : Fragment() {

    private lateinit var tvOrderInfo: TextView
    private lateinit var tvTotalPrice: TextView
    private lateinit var tvAvailableBonuses: TextView
    private lateinit var tvBonusAmount: TextView
    private lateinit var tvMaxBonus: TextView
    private lateinit var seekBarBonus: SeekBar
    private lateinit var bonusContainer: LinearLayout
    private lateinit var bonusSliderContainer: LinearLayout
    private lateinit var btnPay: Button
    private lateinit var btnPaymentBack: Button
    private lateinit var btnSbp: View
    private lateinit var btnCard: LinearLayout
    private lateinit var ivSbpSelected: TextView
    private lateinit var ivCardSelected: TextView

    // Поля для карты
    private lateinit var etCardNumber: EditText
    private lateinit var etCardExpiry: EditText
    private lateinit var etCardCvv: EditText
    private lateinit var etCardHolder: EditText

    private var selectedPaymentMethod: String? = null
    private var eventTitle: String = ""
    private var eventDate: String = ""
    private var eventTime: String = "19:00"
    private var selectedSeats: List<String> = emptyList()
    private var totalPrice: Double = 0.0
    private var availableBonuses: Int = 0
    private var maxBonusAllowed: Int = 0
    private var currentBonusAmount: Int = 0

    private lateinit var ticketManager: TicketManager
    private lateinit var notificationManager: NotificationManager
    private lateinit var authManager: AuthManager

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_payment, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        authManager = AuthManager(requireContext())
        ticketManager = TicketManager(requireContext())
        notificationManager = NotificationManager(requireContext())

        // Получаем данные из аргументов
        eventTitle = arguments?.getString("eventTitle") ?: "Мероприятие"
        eventDate = arguments?.getString("eventDate") ?: "Дата"
        eventTime = arguments?.getString("eventTime") ?: "19:00"
        selectedSeats = arguments?.getStringArrayList("selectedSeats") ?: emptyList()
        totalPrice = arguments?.getDouble("totalPrice") ?: 0.0

        // Получаем доступные бонусы
        availableBonuses = authManager.getBonusPoints()
        maxBonusAllowed = calculateMaxBonusAllowed()

        initViews(view)
        setupBonusSlider()
        setupCardInput()
        updateOrderInfo()
        setupPaymentMethods()
        setupClickListeners()
    }

    private fun initViews(view: View) {
        tvOrderInfo = view.findViewById(R.id.tvOrderInfo)
        tvTotalPrice = view.findViewById(R.id.tvTotalPrice)
        tvAvailableBonuses = view.findViewById(R.id.tvAvailableBonuses)
        tvBonusAmount = view.findViewById(R.id.tvBonusAmount)
        tvMaxBonus = view.findViewById(R.id.tvMaxBonus)
        seekBarBonus = view.findViewById(R.id.seekBarBonus)
        bonusContainer = view.findViewById(R.id.bonusContainer)
        bonusSliderContainer = view.findViewById(R.id.bonusSliderContainer)
        btnPay = view.findViewById(R.id.btnPay)
        btnPaymentBack = view.findViewById(R.id.btnPaymentBack)
        btnSbp = view.findViewById(R.id.btnSbp)
        btnCard = view.findViewById(R.id.btnCard)
        ivSbpSelected = view.findViewById(R.id.ivSbpSelected)
        ivCardSelected = view.findViewById(R.id.ivCardSelected)

        // Поля карты
        etCardNumber = view.findViewById(R.id.etCardNumber)
        etCardExpiry = view.findViewById(R.id.etCardExpiry)
        etCardCvv = view.findViewById(R.id.etCardCvv)
        etCardHolder = view.findViewById(R.id.etCardHolder)

        // Показываем доступные бонусы
        tvAvailableBonuses.text = availableBonuses.toString()

        // Показываем максимально доступный бонус
        tvMaxBonus.text = maxBonusAllowed.toString()

        // Проверяем, есть ли бонусы
        if (availableBonuses > 0 && maxBonusAllowed > 0) {
            bonusContainer.visibility = View.VISIBLE
            bonusSliderContainer.visibility = View.VISIBLE
        } else {
            bonusContainer.visibility = View.GONE
            bonusSliderContainer.visibility = View.GONE
        }
    }

    private fun calculateMaxBonusAllowed(): Int {
        // Максимум 50% от суммы или доступные бонусы
        val maxFromPrice = (totalPrice * 0.5).toInt()
        return minOf(maxFromPrice, availableBonuses)
    }

    private fun setupBonusSlider() {
        // Устанавливаем максимальное значение ползунка
        seekBarBonus.max = maxBonusAllowed
        seekBarBonus.progress = 0

        // Обновляем отображение текущего значения
        updateBonusDisplay(0)

        // Обработчик изменения ползунка
        seekBarBonus.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    currentBonusAmount = progress
                    updateBonusDisplay(progress)
                    updateTotalPriceWithBonus(progress)
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) {
                // Не требуется
            }

            override fun onStopTrackingTouch(seekBar: SeekBar) {
                // Не требуется
            }
        })
    }

    private fun updateBonusDisplay(bonusAmount: Int) {
        tvBonusAmount.text = bonusAmount.toString()
    }

    private fun setupClickListeners() {
        btnPay.setOnClickListener {
            processPayment()
        }

        btnPaymentBack.setOnClickListener {
            // Возврат на предыдущий экран
            parentFragmentManager.popBackStack()
        }

        // Остальные слушатели устанавливаются в setupPaymentMethods()
    }

    private fun setupCardInput() {
        // Форматирование номера карты (группы по 4 цифры)
        etCardNumber.addTextChangedListener(object : TextWatcher {
            private var isFormatting = false

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                if (isFormatting) return
                isFormatting = true

                val text = s.toString().replace(" ", "")
                if (text.length > 0) {
                    val formatted = StringBuilder()
                    for (i in text.indices) {
                        if (i > 0 && i % 4 == 0) {
                            formatted.append(" ")
                        }
                        formatted.append(text[i])
                    }
                    etCardNumber.removeTextChangedListener(this)
                    etCardNumber.setText(formatted.toString())
                    etCardNumber.setSelection(formatted.length)
                    etCardNumber.addTextChangedListener(this)
                }

                isFormatting = false
            }
        })

        // Форматирование срока действия (ММ/ГГ)
        etCardExpiry.addTextChangedListener(object : TextWatcher {
            private var isFormatting = false

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                if (isFormatting) return
                isFormatting = true

                val text = s.toString().replace("/", "")
                if (text.length >= 2) {
                    val month = text.substring(0, 2)
                    val year = if (text.length > 2) text.substring(2) else ""
                    val formatted = "$month/${year.take(2)}"

                    etCardExpiry.removeTextChangedListener(this)
                    etCardExpiry.setText(formatted)
                    etCardExpiry.setSelection(formatted.length)
                    etCardExpiry.addTextChangedListener(this)

                    // Проверяем месяц
                    val monthInt = month.toIntOrNull()
                    if (monthInt != null && (monthInt < 1 || monthInt > 12)) {
                        etCardExpiry.error = "Неверный месяц"
                    } else {
                        etCardExpiry.error = null
                    }
                }

                isFormatting = false
            }
        })
    }

    private fun updateOrderInfo() {
        val userName = getUserName()
        tvOrderInfo.text = """
            📅 Мероприятие: $eventTitle
            📅 Дата: ${formatDate(eventDate)}
            ⏰ Время: $eventTime
            💺 Места: ${selectedSeats.joinToString(", ")}
            🔢 Количество: ${selectedSeats.size}
            👤 На имя: $userName
        """.trimIndent()

        updateTotalPriceWithBonus(0)
    }

    private fun updateTotalPriceWithBonus(bonusAmount: Int) {
        val finalPrice = totalPrice - bonusAmount

        if (bonusAmount > 0) {
            tvTotalPrice.text = """
                💰 Итого: ${totalPrice.toInt()} руб.
                🎁 Использовано бонусов: $bonusAmount руб.
                💵 К оплате: ${finalPrice.toInt()} руб.
            """.trimIndent()
        } else {
            tvTotalPrice.text = "💰 Итого: ${totalPrice.toInt()} руб."
        }
    }

    private fun setupPaymentMethods() {
        btnSbp.setOnClickListener {
            selectPaymentMethod("SBP")
            hideCardFields()
        }

        btnCard.setOnClickListener {
            selectPaymentMethod("CARD")
            showCardFields()
        }

        // По умолчанию выбираем карту и показываем поля
        selectPaymentMethod("CARD")
        showCardFields()
    }

    private fun selectPaymentMethod(method: String) {
        selectedPaymentMethod = method

        when (method) {
            "SBP" -> {
                ivSbpSelected.text = "🔘"
                ivCardSelected.text = "⚪"
                btnPay.text = "✅ Оплатить через СБП"
            }
            "CARD" -> {
                ivSbpSelected.text = "⚪"
                ivCardSelected.text = "🔘"
                btnPay.text = "✅ Оплатить картой"
            }
        }

        btnPay.isEnabled = true
    }

    private fun showCardFields() {
        etCardNumber.visibility = View.VISIBLE
        etCardExpiry.visibility = View.VISIBLE
        etCardCvv.visibility = View.VISIBLE
        etCardHolder.visibility = View.VISIBLE
    }

    private fun hideCardFields() {
        etCardNumber.visibility = View.GONE
        etCardExpiry.visibility = View.GONE
        etCardCvv.visibility = View.GONE
        etCardHolder.visibility = View.GONE
    }

    private fun validatePayment(): Boolean {
        if (selectedPaymentMethod == null) {
            Toast.makeText(requireContext(), "❌ Выберите способ оплаты", Toast.LENGTH_SHORT).show()
            return false
        }

        if (selectedPaymentMethod == "CARD") {
            // Проверяем данные карты
            val cardNumber = etCardNumber.text.toString().replace(" ", "")
            val cardExpiry = etCardExpiry.text.toString()
            val cardCvv = etCardCvv.text.toString()
            val cardHolder = etCardHolder.text.toString()

            if (cardNumber.length < 16) {
                etCardNumber.error = "❌ Неверный номер карты"
                return false
            }

            if (cardExpiry.length != 5 || !cardExpiry.contains("/")) {
                etCardExpiry.error = "❌ Неверный срок действия"
                return false
            }

            if (cardCvv.length != 3) {
                etCardCvv.error = "❌ Неверный CVV"
                return false
            }

            if (cardHolder.trim().isEmpty()) {
                etCardHolder.error = "❌ Введите имя владельца"
                return false
            }
        }

        return true
    }

    private fun processPayment() {
        if (!validatePayment()) {
            return
        }

        // Используем текущее количество бонусов из ползунка
        val bonusAmount = currentBonusAmount

        // Показываем индикатор загрузки
        btnPay.text = "💳 Обработка..."
        btnPay.isEnabled = false

        CoroutineScope(Dispatchers.Main).launch {
            try {
                // 1. Обновляем бонусы в Supabase
                val newBonusPoints = availableBonuses - bonusAmount
                val userId = authManager.getSupabaseUserId()

                var supabaseUpdated = false
                if (!userId.isNullOrEmpty()) {
                    // Используем прямой HTTP метод для обновления бонусов
                    supabaseUpdated = updateBonusesInSupabaseDirect(userId, newBonusPoints)
                }

                // 2. Сохраняем локально в любом случае
                authManager.saveBonusPoints(newBonusPoints)

                // 3. Создаем новый билет
                val newTicket = createNewTicket(bonusAmount)

                // 4. Сохраняем билет
                ticketManager.addTicket(newTicket)

                // 5. Планируем умные напоминания
                notificationManager.scheduleEventReminders(newTicket)

                // 6. Показываем результат
                val message = if (supabaseUpdated) {
                    "✅ Оплата прошла успешно! Использовано $bonusAmount бонусов"
                } else {
                    "✅ Оплата прошла успешно! Использовано $bonusAmount бонусов (локально)"
                }

                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()

                // 7. Переходим к билетам
                (requireActivity() as? MainActivity)?.navigateToTicketsAfterPayment(
                    eventTitle = eventTitle,
                    selectedSeats = ArrayList(selectedSeats),
                    totalPrice = totalPrice
                )

            } catch (e: Exception) {
                println("❌ [PAYMENT] Error processing payment: ${e.message}")
                e.printStackTrace()
                Toast.makeText(requireContext(), "❌ Ошибка оплаты: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                // Восстанавливаем кнопку
                btnPay.text = "✅ Оплатить"
                btnPay.isEnabled = true
            }
        }
    }

    private suspend fun updateBonusesInSupabaseDirect(userId: String, newBonusPoints: Int): Boolean {
        return try {
            println("🎯 [PAYMENT] Updating bonuses after payment: eq.$userId")

            val client = okhttp3.OkHttpClient()
            val url = "https://zurfcsdkuigchuqdqxrj.supabase.co/rest/v1/profiles?id=eq.$userId"

            val json = """
                {
                    "bonus_points": $newBonusPoints
                }
            """.trimIndent()

            val request = okhttp3.Request.Builder()
                .url(url)
                .patch(okhttp3.RequestBody.create("application/json".toMediaType(), json))
                .addHeader("apikey", "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Inp1cmZjc2RrdWlnY2h1cWRxeHJqIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjM1OTcxMDQsImV4cCI6MjA3OTE3MzEwNH0.OawiJUKUMuqJtywJE009ZiHnrehyXbRPybPDsXFHS4o")
                .addHeader("Authorization", "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Inp1cmZjc2RrdWlnY2h1cWRxeHJqIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjM1OTcxMDQsImV4cCI6MjA3OTE3MzEwNH0.OawiJUKUMuqJtywJE009ZiHnrehyXbRPybPDsXFHS4o")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "return=representation")
                .build()

            val response = client.newCall(request).execute()
            val success = response.isSuccessful

            if (success) {
                println("✅ [PAYMENT] Bonuses updated in Supabase after payment")
            } else {
                println("❌ [PAYMENT] Failed to update bonuses: ${response.code}")
            }

            success
        } catch (e: Exception) {
            println("❌ [PAYMENT] Error updating bonuses: ${e.message}")
            false
        }
    }

    private fun createNewTicket(bonusAmount: Int): EventTicket {
        val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val ticketId = generateTicketId()
        val eventId = eventTitle.hashCode().and(0x7fffffff)

        return EventTicket(
            ticketId = ticketId,
            eventId = eventId,
            eventTitle = eventTitle,
            eventCategory = getEventCategoryFromTitle(eventTitle),
            venue = getVenueFromEventTitle(eventTitle),
            eventDate = eventDate,
            eventTime = eventTime,
            quantity = selectedSeats.size,
            totalPrice = totalPrice,
            purchaseDate = currentDate,
            seats = selectedSeats,
            bonusUsed = bonusAmount // Сохраняем количество использованных бонусов
        )
    }

    private fun generateTicketId(): Int {
        return (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
    }

    private fun getEventCategoryFromTitle(title: String): String {
        return when {
            title.contains("рок", ignoreCase = true) ||
                    title.contains("джаз", ignoreCase = true) ||
                    title.contains("классика", ignoreCase = true) -> "Музыка"
            title.contains("футбол", ignoreCase = true) ||
                    title.contains("баскетбол", ignoreCase = true) ||
                    title.contains("хоккей", ignoreCase = true) -> "Спорт"
            title.contains("кино", ignoreCase = true) ||
                    title.contains("фильм", ignoreCase = true) -> "Кино"
            title.contains("театр", ignoreCase = true) ||
                    title.contains("балет", ignoreCase = true) -> "Театр"
            else -> "Разное"
        }
    }

    private fun getVenueFromEventTitle(title: String): String {
        return when {
            title.contains("стадион", ignoreCase = true) -> "Стадион"
            title.contains("клуб", ignoreCase = true) -> "Клуб"
            title.contains("кинотеатр", ignoreCase = true) -> "Кинотеатр"
            title.contains("театр", ignoreCase = true) -> "Театр"
            else -> "Городская площадка"
        }
    }

    private fun getUserName(): String {
        val fullName = authManager.getUserFullName()
        return if (!fullName.isNullOrEmpty()) {
            fullName
        } else {
            val name = authManager.getUserName()
            name ?: "Гость"
        }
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