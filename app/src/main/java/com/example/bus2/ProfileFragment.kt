package com.example.bus2

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.bus2.utils.AuthManager
import com.example.bus2.utils.NotificationManager
import com.example.bus2.utils.PromoCodeResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

class ProfileFragment : Fragment() {

    private lateinit var authManager: AuthManager
    private lateinit var notificationManager: NotificationManager

    // Основные контейнеры
    private lateinit var guestContainer: LinearLayout
    private lateinit var profileContainer: LinearLayout

    // Элементы профиля
    private lateinit var tvProfileName: TextView
    private lateinit var tvProfilePhone: TextView
    private lateinit var tvProfileBonus: TextView
    private lateinit var tvProfileEmail: TextView
    private lateinit var tvProfileStatus: TextView
    private lateinit var btnEditProfile: Button
    private lateinit var btnProfileBack: Button
    private lateinit var btnProfileLogout: Button
    private lateinit var btnProfileAuth: Button

    // Бонусы и промокоды
    private lateinit var btnShowPromo: Button
    private lateinit var btnBonusBurn: Button
    private lateinit var btnBonusEarn: Button
    private lateinit var promoCodeContainer: LinearLayout
    private lateinit var etPromoCode: EditText
    private lateinit var btnApplyPromo: Button

    // Настройки
    private lateinit var settingsHeader: LinearLayout
    private lateinit var settingsContent: LinearLayout
    private lateinit var tvSettingsArrow: TextView
    private lateinit var btnLangRussian: Button
    private lateinit var btnLangEnglish: Button
    private lateinit var btnThemeLight: Button
    private lateinit var btnThemeDark: Button

    // Лояльность
    private lateinit var loyaltyHeader: LinearLayout
    private lateinit var loyaltyContent: LinearLayout
    private lateinit var tvLoyaltyArrow: TextView
    private lateinit var btnLoyaltyInfo: Button

    // Supabase статус
    private lateinit var tvSupabaseStatus: TextView

    private var isSettingsExpanded = false
    private var isLoyaltyExpanded = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        authManager = AuthManager(requireContext())
        notificationManager = NotificationManager(requireContext())
        initializeViews(view)
        setupClickListeners()
        setupKeyboardClosing(view)

        checkAuthStatus()
        loadUserSettings()
        setupBackButton()
        checkSupabaseStatus()

        // 🔥 ТЕСТ ПРОФИЛЯ
        testProfileFunctionality()
    }

    private fun initializeViews(view: View) {
        // Контейнеры
        guestContainer = view.findViewById(R.id.guestContainer)
        profileContainer = view.findViewById(R.id.profileContainer)

        // Основные элементы
        tvProfileName = view.findViewById(R.id.tvProfileName)
        tvProfilePhone = view.findViewById(R.id.tvProfilePhone)
        tvProfileBonus = view.findViewById(R.id.tvProfileBonus)
        tvProfileEmail = view.findViewById(R.id.tvProfileEmail)
        tvProfileStatus = view.findViewById(R.id.tvProfileStatus)
        btnEditProfile = view.findViewById(R.id.btnEditProfile)
        btnProfileBack = view.findViewById(R.id.btnProfileBack)
        btnProfileLogout = view.findViewById(R.id.btnProfileLogout)
        btnProfileAuth = view.findViewById(R.id.btnProfileAuth)

        // Бонусы и промокоды
        btnShowPromo = view.findViewById(R.id.btnShowPromo)
        btnBonusBurn = view.findViewById(R.id.btnBonusBurn)
        btnBonusEarn = view.findViewById(R.id.btnBonusEarn)
        promoCodeContainer = view.findViewById(R.id.promoCodeContainer)
        etPromoCode = view.findViewById(R.id.etPromoCode)
        btnApplyPromo = view.findViewById(R.id.btnApplyPromo)

        // Настройки
        settingsHeader = view.findViewById(R.id.settingsHeader)
        settingsContent = view.findViewById(R.id.settingsContent)
        tvSettingsArrow = view.findViewById(R.id.tvSettingsArrow)
        btnLangRussian = view.findViewById(R.id.btnLangRussian)
        btnLangEnglish = view.findViewById(R.id.btnLangEnglish)
        btnThemeLight = view.findViewById(R.id.btnThemeLight)
        btnThemeDark = view.findViewById(R.id.btnThemeDark)

        // Лояльность
        loyaltyHeader = view.findViewById(R.id.loyaltyHeader)
        loyaltyContent = view.findViewById(R.id.loyaltyContent)
        tvLoyaltyArrow = view.findViewById(R.id.tvLoyaltyArrow)
        btnLoyaltyInfo = view.findViewById(R.id.btnLoyaltyInfo)

        // Supabase статус
        tvSupabaseStatus = view.findViewById(R.id.tvSupabaseStatus)
    }

    // 🔥 НАСТРОЙКА ЗАКРЫТИЯ КЛАВИАТУРЫ
    private fun setupKeyboardClosing(view: View) {
        val mainContainer = view.findViewById<LinearLayout>(R.id.profileContainer)
        val guestContainer = view.findViewById<LinearLayout>(R.id.guestContainer)

        val containers = listOf(mainContainer, guestContainer)

        containers.forEach { container ->
            container?.setOnClickListener {
                hideKeyboard()
            }
        }

        etPromoCode.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_DONE) {
                applyPromoCode()
                hideKeyboard()
                true
            } else {
                false
            }
        }
    }

    private fun hideKeyboard() {
        val view = requireActivity().currentFocus
        view?.let {
            val imm = requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
            imm.hideSoftInputFromWindow(it.windowToken, 0)
        }
    }

    private fun setupClickListeners() {
        btnEditProfile.setOnClickListener {
            navigateToEditProfile()
        }

        btnProfileAuth.setOnClickListener {
            showAuthDialog()
        }

        btnProfileLogout.setOnClickListener {
            showLogoutConfirmation()
        }

        // 🔥 ИЗМЕНЕНО: Добавляем кнопку настроек уведомлений в раздел настроек
        val btnNotificationTime = view?.findViewById<Button>(R.id.btnNotificationTime)
        btnNotificationTime?.setOnClickListener {
            showNotificationSettingsDialog()
        }

        // Бонусы и промокоды
        btnShowPromo.setOnClickListener {
            togglePromoContainer()
        }

        btnApplyPromo.setOnClickListener {
            applyPromoCode()
        }

        btnBonusBurn.setOnClickListener {
            showBurnDateInfo()
        }

        btnBonusEarn.setOnClickListener {
            showAvailablePromoCodes() // 🔥 ИЗМЕНЕНО: Показываем доступные промокоды
        }

        // Настройки
        settingsHeader.setOnClickListener {
            toggleSettings()
        }

        btnLangRussian.setOnClickListener {
            setLanguage("ru")
        }

        btnLangEnglish.setOnClickListener {
            setLanguage("en")
        }

        btnThemeLight.setOnClickListener {
            setTheme("light")
        }

        btnThemeDark.setOnClickListener {
            setTheme("dark")
        }

        // Лояльность
        loyaltyHeader.setOnClickListener {
            toggleLoyalty()
        }

        btnLoyaltyInfo.setOnClickListener {
            showLoyaltyDetails()
        }

        // Supabase статус
        tvSupabaseStatus.setOnClickListener {
            showSupabaseStatusDetails()
        }
    }

    // 🔥 УПРОЩЕННАЯ НАСТРОЙКА КНОПКИ "НАЗАД"
    private fun setupBackButton() {
        btnProfileBack.visibility = View.VISIBLE
        btnProfileBack.setOnClickListener {
            if (parentFragmentManager.backStackEntryCount > 0) {
                parentFragmentManager.popBackStack()
            } else {
                val eventsFragment = EventsFragment()
                requireActivity().supportFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, eventsFragment)
                    .commit()
            }
        }
    }

    // 🔥 НОВЫЙ МЕТОД: ДИАЛОГ НАСТРОЕК УВЕДОМЛЕНИЙ
    private fun showNotificationSettingsDialog() {
        val currentSettings = notificationManager.getNotificationSettings()

        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_notification_settings, null)

        val switchNotifications = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchNotifications)
        val switchReminder24h = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchReminder24h)
        val switchReminder12h = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchReminder12h)
        val switchReminder6h = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchReminder6h)
        val switchReminder3h = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchReminder3h)
        val switchReminder1h = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchReminder1h)
        val switchReminder30min = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchReminder30min)
        val switchReminder15min = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchReminder15min)
        val switchPurchaseConfirmations = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchPurchaseConfirmations)
        val switchEventUpdates = dialogView.findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchEventUpdates)

        // Устанавливаем текущие значения
        switchNotifications.isChecked = currentSettings[NotificationManager.KEY_ALL_NOTIFICATIONS] ?: true
        switchReminder24h.isChecked = currentSettings[NotificationManager.KEY_REMINDER_24H] ?: true
        switchReminder12h.isChecked = currentSettings[NotificationManager.KEY_REMINDER_12H] ?: true
        switchReminder6h.isChecked = currentSettings[NotificationManager.KEY_REMINDER_6H] ?: true
        switchReminder3h.isChecked = currentSettings[NotificationManager.KEY_REMINDER_3H] ?: false
        switchReminder1h.isChecked = currentSettings[NotificationManager.KEY_REMINDER_1H] ?: true
        switchReminder30min.isChecked = currentSettings[NotificationManager.KEY_REMINDER_30MIN] ?: false
        switchReminder15min.isChecked = currentSettings[NotificationManager.KEY_REMINDER_15MIN] ?: true
        switchPurchaseConfirmations.isChecked = currentSettings[NotificationManager.KEY_PURCHASE_CONFIRMATIONS] ?: true
        switchEventUpdates.isChecked = currentSettings[NotificationManager.KEY_EVENT_UPDATES] ?: true

        // Блокируем дочерние настройки если основные уведомления выключены
        val childSwitches = listOf(
            switchReminder24h, switchReminder12h, switchReminder6h, switchReminder3h,
            switchReminder1h, switchReminder30min, switchReminder15min,
            switchPurchaseConfirmations, switchEventUpdates
        )

        switchNotifications.setOnCheckedChangeListener { _, isChecked ->
            childSwitches.forEach { it.isEnabled = isChecked }
        }

        // Применяем начальное состояние
        childSwitches.forEach { it.isEnabled = switchNotifications.isChecked }

        val btnSaveSettings = dialogView.findViewById<Button>(R.id.btnSaveSettings)
        val btnCancelSettings = dialogView.findViewById<Button>(R.id.btnCancelSettings)

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("🔔 Настройки уведомлений")
            .setView(dialogView)
            .create()

        btnSaveSettings.setOnClickListener {
            val newSettings = mapOf(
                NotificationManager.KEY_ALL_NOTIFICATIONS to switchNotifications.isChecked,
                NotificationManager.KEY_REMINDER_24H to switchReminder24h.isChecked,
                NotificationManager.KEY_REMINDER_12H to switchReminder12h.isChecked,
                NotificationManager.KEY_REMINDER_6H to switchReminder6h.isChecked,
                NotificationManager.KEY_REMINDER_3H to switchReminder3h.isChecked,
                NotificationManager.KEY_REMINDER_1H to switchReminder1h.isChecked,
                NotificationManager.KEY_REMINDER_30MIN to switchReminder30min.isChecked,
                NotificationManager.KEY_REMINDER_15MIN to switchReminder15min.isChecked,
                NotificationManager.KEY_PURCHASE_CONFIRMATIONS to switchPurchaseConfirmations.isChecked,
                NotificationManager.KEY_EVENT_UPDATES to switchEventUpdates.isChecked
            )

            notificationManager.saveNotificationSettings(newSettings)
            Toast.makeText(requireContext(), "✅ Настройки уведомлений сохранены", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        btnCancelSettings.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun togglePromoContainer() {
        if (promoCodeContainer.visibility == View.VISIBLE) {
            promoCodeContainer.visibility = View.GONE
            btnShowPromo.text = "Есть промокод?"
            hideKeyboard()
        } else {
            promoCodeContainer.visibility = View.VISIBLE
            btnShowPromo.text = "Скрыть"
            etPromoCode.requestFocus()
            etPromoCode.postDelayed({
                val imm = requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                imm.showSoftInput(etPromoCode, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
            }, 100)
        }
    }

    // 🔥 ОБНОВЛЕННЫЙ МЕТОД ДЛЯ ПРОМОКОДОВ С УЛУЧШЕННОЙ ЛОГИКОЙ
    private fun applyPromoCode() {
        val promoCode = etPromoCode.text.toString().trim()
        if (promoCode.isEmpty()) {
            Toast.makeText(requireContext(), "Введите промокод", Toast.LENGTH_SHORT).show()
            return
        }

        // Показываем индикатор загрузки
        btnApplyPromo.text = "Применяется..."
        btnApplyPromo.isEnabled = false

        CoroutineScope(Dispatchers.Main).launch {
            try {
                println("🎁 [PROFILE] Starting promo code application: $promoCode")

                val result = authManager.applyPromoCode(promoCode)

                if (result.success) {
                    // Успешное применение промокода
                    tvProfileBonus.text = "🎁 Мои бонусы: ${result.newTotal}"

                    val message = if (result.usedSupabase) {
                        "✅ Промокод применен! +${result.bonusAmount} бонусов (синхронизировано)"
                    } else {
                        "✅ Промокод применен! +${result.bonusAmount} бонусов (только локально)"
                    }

                    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()

                    // Скрываем поле промокода
                    promoCodeContainer.visibility = View.GONE
                    btnShowPromo.text = "Есть промокод?"
                    etPromoCode.setText("")
                    hideKeyboard()

                    println("✅ [PROFILE] Promo code applied successfully: ${result.bonusAmount} points")

                    // 🔥 ПРОВЕРКА СИНХРОНИЗАЦИИ
                    val supabaseUserId = authManager.getSupabaseUserId()
                    if (!supabaseUserId.isNullOrEmpty() && result.usedSupabase) {
                        // Ждем немного перед проверкой
                        kotlinx.coroutines.delay(1000)
                        val syncedBonuses = authManager.getBonusesFromSupabase(supabaseUserId)
                        if (syncedBonuses == result.newTotal) {
                            println("✅ [PROFILE] Bonuses properly synced with Supabase: $syncedBonuses")
                        } else {
                            println("⚠️ [PROFILE] Bonuses sync mismatch. Expected: ${result.newTotal}, Got: $syncedBonuses")
                            // Автоматически корректируем
                            tvProfileBonus.text = "🎁 Мои бонусы: $syncedBonuses"
                            authManager.saveBonusPoints(syncedBonuses)
                        }
                    }

                } else {
                    // Ошибка применения промокода
                    val errorMsg = result.errorMessage ?: "Неизвестная ошибка"
                    Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_SHORT).show()
                    println("❌ [PROFILE] Promo code error: $errorMsg")
                }

            } catch (e: Exception) {
                println("❌ [PROFILE] Error applying promo code: ${e.message}")
                e.printStackTrace()
                Toast.makeText(requireContext(), "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                // Восстанавливаем кнопку
                btnApplyPromo.text = "Применить"
                btnApplyPromo.isEnabled = true
            }
        }
    }

    // 🔥 НОВЫЙ МЕТОД: ПОКАЗ ДОСТУПНЫХ ПРОМОКОДОВ
    private fun showAvailablePromoCodes() {
        val promoCodesInfo = """
            🎁 ДОСТУПНЫЕ ПРОМОКОДЫ:
            
            • WELCOME100 - 100 бонусов
            • SUMMER200 - 200 бонусов  
            • EVENT300 - 300 бонусов
            • TEST500 - 500 бонусов
            • 12345 - 100 бонусов (старый код)
            
            Введите любой из этих кодов для получения бонусов!
        """.trimIndent()

        AlertDialog.Builder(requireContext())
            .setTitle("Промокоды")
            .setMessage(promoCodesInfo)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showBurnDateInfo() {
        Toast.makeText(requireContext(), "Бонусы сгорят через 30 дней", Toast.LENGTH_SHORT).show()
    }

    private fun showHowToEarnInfo() {
        showAvailablePromoCodes() // 🔥 ЗАМЕНЕНО НА ПОКАЗ ПРОМОКОДОВ
    }

    private fun toggleSettings() {
        isSettingsExpanded = !isSettingsExpanded
        if (isSettingsExpanded) {
            settingsContent.visibility = View.VISIBLE
            tvSettingsArrow.text = "▲"
        } else {
            settingsContent.visibility = View.GONE
            tvSettingsArrow.text = "▼"
        }
    }

    private fun toggleLoyalty() {
        isLoyaltyExpanded = !isLoyaltyExpanded
        if (isLoyaltyExpanded) {
            loyaltyContent.visibility = View.VISIBLE
            tvLoyaltyArrow.text = "▲"
        } else {
            loyaltyContent.visibility = View.GONE
            tvLoyaltyArrow.text = "▼"
        }
    }

    private fun setLanguage(language: String) {
        authManager.saveLanguageSetting(language)
        updateLanguageButtons(language)
        Toast.makeText(requireContext(), "Появится в следующем обновлении", Toast.LENGTH_SHORT).show()
    }

    private fun setTheme(theme: String) {
        authManager.saveThemeSetting(theme)
        updateThemeButtons(theme)
        Toast.makeText(requireContext(), "Появится в следующем обновлении", Toast.LENGTH_SHORT).show()
    }

    private fun updateLanguageButtons(selectedLanguage: String) {
        if (selectedLanguage == "ru") {
            btnLangRussian.setBackgroundResource(R.drawable.button_tab_selected)
            btnLangEnglish.setBackgroundResource(R.drawable.button_tab_unselected)
        } else {
            btnLangRussian.setBackgroundResource(R.drawable.button_tab_unselected)
            btnLangEnglish.setBackgroundResource(R.drawable.button_tab_selected)
        }
    }

    private fun updateThemeButtons(selectedTheme: String) {
        if (selectedTheme == "light") {
            btnThemeLight.setBackgroundResource(R.drawable.button_tab_selected)
            btnThemeDark.setBackgroundResource(R.drawable.button_tab_unselected)
        } else {
            btnThemeLight.setBackgroundResource(R.drawable.button_tab_unselected)
            btnThemeDark.setBackgroundResource(R.drawable.button_tab_selected)
        }
    }

    private fun showLoyaltyDetails() {
        Toast.makeText(requireContext(), "Условия программы лояльности", Toast.LENGTH_SHORT).show()
    }

    // 🔥 ТЕСТ ФУНКЦИОНАЛЬНОСТИ ПРОФИЛЯ
    private fun testProfileFunctionality() {
        println("🔍 [PROFILE TEST] Starting tests...")

        val authStatus = authManager.checkAuthStatus()
        println("🔍 [PROFILE TEST] Auth status: $authStatus")

        val userData = authManager.getUserDataForDisplay()
        println("🔍 [PROFILE TEST] User data: $userData")

        val settings = authManager.getProfileData()
        println("🔍 [PROFILE TEST] Settings: $settings")

        val debugInfo = authManager.getAuthDebugInfo()
        println("🔍 [PROFILE DEBUG] $debugInfo")
    }

    private fun checkAuthStatus() {
        println("🔐 [PROFILE] Checking auth status...")

        if (authManager.isLoggedIn()) {
            println("🔐 [PROFILE] User is logged in, showing profile")
            showProfile()
            loadUserProfile()
        } else {
            println("🔐 [PROFILE] User is not logged in, showing guest view")
            showGuestView()
        }
    }

    private fun showGuestView() {
        guestContainer.visibility = View.VISIBLE
        profileContainer.visibility = View.GONE
        btnEditProfile.visibility = View.GONE
        updateSupabaseStatus("❌ Не авторизован")
    }

    private fun showProfile() {
        guestContainer.visibility = View.GONE
        profileContainer.visibility = View.VISIBLE
        btnEditProfile.visibility = View.VISIBLE
        updateSupabaseStatus("✅ Авторизован")
    }

    // 🔥 УПРОЩЕННАЯ НАВИГАЦИЯ К РЕДАКТИРОВАНИЮ ПРОФИЛЯ
    private fun navigateToEditProfile() {
        val editProfileFragment = EditProfileFragment()
        requireActivity().supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, editProfileFragment)
            .addToBackStack("edit_profile")
            .commit()
    }

    private fun showAuthDialog() {
        try {
            val loginDialog = LoginDialogFragment()
            loginDialog.setOnLoginSuccessListener {
                showProfile()
                loadUserProfile()
                checkSupabaseStatus()
                Toast.makeText(requireContext(), "Добро пожаловать!", Toast.LENGTH_SHORT).show()
            }
            loginDialog.show(parentFragmentManager, "login_dialog")
        } catch (e: Exception) {
            showToast("Ошибка открытия диалога входа")
        }
    }

    // 🔥 ОБНОВЛЕННЫЙ МЕТОД ЗАГРУЗКИ ПРОФИЛЯ С SUPABASE БОНУСАМИ
    private fun loadUserProfile() {
        if (authManager.isLoggedIn()) {
            showUserProfile()

            CoroutineScope(Dispatchers.Main).launch {
                try {
                    val supabaseUser = authManager.getSupabaseCurrentUser()
                    if (supabaseUser != null) {
                        authManager.saveSupabaseUserId(supabaseUser.id.toString())
                        authManager.syncBonusesWithSupabase(supabaseUser.id.toString())
                        updateProfileWithSupabaseData(supabaseUser)
                        println("🔐 [PROFILE] Profile loaded from Supabase: ${supabaseUser.email}")
                    } else {
                        println("🔐 [PROFILE] No active Supabase session, using local data")
                        showUserProfile()
                    }
                } catch (e: Exception) {
                    println("🔐 [PROFILE] Error loading from Supabase: ${e.message}")
                    showUserProfile()
                }
            }
        }
    }

    private fun showUserProfile() {
        val userName = authManager.getUserFullName() ?: authManager.getUserName() ?: "Пользователь"
        val userPhone = authManager.getUserPhone() ?: "Не указан"
        val userEmail = authManager.getUserEmail() ?: "Не указан"
        val bonusPoints = authManager.getBonusPoints()

        tvProfileName.text = userName
        tvProfilePhone.text = userPhone
        tvProfileEmail.text = userEmail
        tvProfileBonus.text = "🎁 Мои бонусы: $bonusPoints"

        CoroutineScope(Dispatchers.Main).launch {
            val isSupabaseActive = authManager.checkSupabaseSessionActive()
            tvProfileStatus.text = if (isSupabaseActive) {
                "✅ Аккаунт Supabase активен"
            } else {
                "🟡 Локальная сессия"
            }
        }
    }

    // 🔥 ОБНОВЛЕННЫЙ МЕТОД ДЛЯ ОБНОВЛЕНИЯ ДАННЫХ ИЗ SUPABASE
    private fun updateProfileWithSupabaseData(supabaseUser: com.example.bus2.api.SupabaseUser) {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val fullName = supabaseUser.getDisplayName()
                val phone = supabaseUser.getDisplayPhone()
                val email = supabaseUser.email ?: "Не указан"

                val bonusPoints = authManager.getBonusesFromSupabase(supabaseUser.id.toString())
                authManager.saveBonusPoints(bonusPoints)

                tvProfileName.text = fullName
                tvProfilePhone.text = phone
                tvProfileEmail.text = email
                tvProfileBonus.text = "🎁 Мои бонусы: $bonusPoints"
                tvProfileStatus.text = "✅ Аккаунт Supabase активен"

                authManager.saveUserProfile(fullName, phone, email)

                println("✅ [PROFILE] Profile updated with Supabase data, bonuses: $bonusPoints")
            } catch (e: Exception) {
                val localBonusPoints = authManager.getBonusPoints()
                tvProfileBonus.text = "🎁 Мои бонусы: $localBonusPoints"
                println("❌ [PROFILE] Error updating profile with Supabase data: ${e.message}")
            }
        }
    }

    private fun loadUserSettings() {
        val savedLanguage = authManager.getLanguageSetting() ?: "ru"
        updateLanguageButtons(savedLanguage)

        val savedTheme = authManager.getThemeSetting() ?: "light"
        updateThemeButtons(savedTheme)
    }

    private fun showLogoutConfirmation() {
        AlertDialog.Builder(requireContext())
            .setTitle("Выход из аккаунта")
            .setMessage("Вы уверены, что хотите выйти?")
            .setPositiveButton("Выйти") { dialog, which ->
                logoutUser()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun logoutUser() {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                println("🔐 [PROFILE] Starting logout...")
                val success = authManager.supabaseSignOut()

                if (success) {
                    Toast.makeText(requireContext(), "✅ Выход выполнен успешно", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), "✅ Выход выполнен", Toast.LENGTH_SHORT).show()
                }

                showGuestView()
                updateSupabaseStatus("❌ Не авторизован")

            } catch (e: Exception) {
                println("🔐 [PROFILE] Exception during logout: ${e.message}")
                Toast.makeText(requireContext(), "✅ Выход выполнен", Toast.LENGTH_SHORT).show()
                authManager.logoutWithClear()
                showGuestView()
                updateSupabaseStatus("❌ Не авторизован")
            }
        }
    }

    private fun checkSupabaseStatus() {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val authStatus = authManager.getAuthStatus()
                println("🔐 [PROFILE] Auth status: $authStatus")

                if (authManager.isLoggedIn()) {
                    val isSupabaseActive = authManager.checkSupabaseSessionActive()
                    if (isSupabaseActive) {
                        updateSupabaseStatus("✅ Supabase активен")
                    } else {
                        updateSupabaseStatus("🟡 Локальная сессия")
                    }
                } else {
                    updateSupabaseStatus("❌ Не авторизован")
                }
            } catch (e: Exception) {
                updateSupabaseStatus("❌ Ошибка подключения")
            }
        }
    }

    private fun updateSupabaseStatus(status: String) {
        tvSupabaseStatus.text = "Статус: $status"

        when {
            status.contains("✅") -> {
                tvSupabaseStatus.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_green_dark))
                tvProfileStatus.text = "✅ Аккаунт Supabase активен"
            }
            status.contains("🟡") -> {
                tvSupabaseStatus.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_orange_dark))
                tvProfileStatus.text = "🟡 Локальная сессия"
            }
            status.contains("❌") -> {
                tvSupabaseStatus.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.holo_red_dark))
                tvProfileStatus.text = "❌ Не авторизован"
            }
            else -> {
                tvSupabaseStatus.setTextColor(ContextCompat.getColor(requireContext(), android.R.color.darker_gray))
                tvProfileStatus.text = "⚪ Статус неизвестен"
            }
        }
    }

    private fun showSupabaseStatusDetails() {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val authStatus = authManager.getAuthStatus()
                val supabaseUser = authManager.getSupabaseCurrentUser()
                val isSupabaseActive = authManager.checkSupabaseSessionActive()

                val statusDetails = buildString {
                    append("🔐 Детали аутентификации:\n\n")
                    append("• Авторизован: ${if (authStatus["isLoggedIn"] == true) "✅ Да" else "❌ Нет"}\n")
                    append("• Email: ${authStatus["userEmail"]}\n")
                    append("• Имя: ${authStatus["userName"]}\n")
                    append("• Бонусы: ${authStatus["bonusPoints"]}\n")
                    append("• Supabase подключение: ${if (isSupabaseActive) "✅ Активно" else "❌ Не активно"}\n")

                    if (supabaseUser != null) {
                        append("\n📧 Supabase пользователь:\n")
                        append("• ID: ${supabaseUser.id}\n")
                        append("• Email: ${supabaseUser.email ?: "Не указан"}\n")
                        append("• Имя: ${supabaseUser.getDisplayName()}\n")
                    } else {
                        append("\n📧 Supabase пользователь: ❌ Не найден\n")
                    }
                }

                AlertDialog.Builder(requireContext())
                    .setTitle("Статус системы")
                    .setMessage(statusDetails)
                    .setPositiveButton("Закрыть", null)
                    .show()

            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Ошибка получения статуса", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showToast(message: String) {
        if (isAdded && context != null) {
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        checkAuthStatus()
        checkSupabaseStatus()

        // 🔥 СИНХРОНИЗАЦИЯ ПРОФИЛЯ И БОНУСОВ С SUPABASE
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val supabaseUser = authManager.getSupabaseCurrentUser()
                if (supabaseUser != null) {
                    updateProfileWithSupabaseData(supabaseUser)

                    // 🔥 СИНХРОНИЗИРУЕМ БОНУСЫ ПРИ КАЖДОМ ОТКРЫТИИ ПРОФИЛЯ
                    authManager.autoSyncBonusesIfNeeded()

                    println("✅ [PROFILE] Profile and bonuses synced with Supabase")
                }
            } catch (e: Exception) {
                println("❌ [PROFILE] Sync failed: ${e.message}")
            }
        }
    }
}