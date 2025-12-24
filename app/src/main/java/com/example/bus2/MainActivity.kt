package com.example.bus2

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.bus2.api.Event
import com.example.bus2.utils.AuthManager
import com.example.bus2.utils.NotificationManager
import com.google.android.material.bottomnavigation.BottomNavigationView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var bottomNavigation: BottomNavigationView
    private lateinit var notificationManager: NotificationManager
    private lateinit var authManager: AuthManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Инициализируем менеджеры
        notificationManager = NotificationManager(this)
        authManager = AuthManager(this)

        // Находим BottomNavigationView
        bottomNavigation = findViewById(R.id.bottom_navigation)

        // Обрабатываем глубокие ссылки из уведомлений
        handleNotificationIntent(intent)

        // 🔥 СИНХРОНИЗИРУЕМ БОНУСЫ ПРИ СТАРТЕ ПРИЛОЖЕНИЯ
        syncBonusesOnAppStart()

        // Показываем фрагмент мероприятий при запуске
        if (savedInstanceState == null) {
            showFragment(EventsFragment())
        }

        // Обрабатываем нажатия на пункты меню
        bottomNavigation.setOnNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_events -> {
                    showFragment(EventsFragment())
                    true
                }
                R.id.nav_tickets -> {
                    showFragment(TicketsFragment())
                    true
                }
                R.id.nav_favorites -> {
                    showFragment(FavoritesFragment())
                    true
                }
                R.id.nav_help -> {
                    showFragment(HelpFragment())
                    true
                }
                else -> false
            }
        }

        // Обновляем бейдж с количеством непрочитанных уведомлений
        updateNotificationBadge()
    }

    // 🔥 МЕТОД ДЛЯ СИНХРОНИЗАЦИИ БОНУСОВ ПРИ СТАРТЕ
    private fun syncBonusesOnAppStart() {
        if (authManager.isLoggedIn()) {
            CoroutineScope(Dispatchers.Main).launch {
                try {
                    println("🚀 [APP] Starting bonus sync on app launch")
                    authManager.autoSyncBonusesIfNeeded()
                } catch (e: Exception) {
                    println("❌ [APP] Error syncing bonuses: ${e.message}")
                }
            }
        }
    }

    private fun handleNotificationIntent(intent: Intent) {
        when {
            intent.hasExtra("navigate_to_tickets") -> {
                // Навигация к билетам из уведомления
                bottomNavigation.selectedItemId = R.id.nav_tickets
                showFragment(TicketsFragment().apply {
                    arguments = Bundle().apply {
                        putBoolean("from_notification", true)
                    }
                })
            }
            intent.hasExtra("navigate_to_event") -> {
                val eventId = intent.getIntExtra("navigate_to_event", -1)
                if (eventId != -1) {
                    // Навигация к конкретному мероприятию
                    bottomNavigation.selectedItemId = R.id.nav_events
                    showFragment(EventsFragment().apply {
                        arguments = Bundle().apply {
                            putInt("highlight_event_id", eventId)
                        }
                    })
                }
            }
        }
    }

    // ИЗМЕНЕНО: Делаем метод публичным
    fun updateNotificationBadge() {
        val unreadCount = notificationManager.getUnreadCount()
        val menu = bottomNavigation.menu
        val helpItem = menu.findItem(R.id.nav_help)

        if (unreadCount > 0) {
            // Показываем бейдж с количеством уведомлений
            helpItem.title = "Помощь 🔔$unreadCount"
        } else {
            helpItem.title = "Помощь"
        }
    }

    private fun showFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    // 🔥 ИСПРАВЛЕННЫЙ МЕТОД: Навигация к профилю (без изменения bottom navigation)
    fun navigateToProfile() {
        // Просто показываем ProfileFragment без изменения выбранного пункта меню
        showFragment(ProfileFragment())
    }

    fun navigateToEvents() {
        bottomNavigation.selectedItemId = R.id.nav_events
        showFragment(EventsFragment())
    }

    fun navigateToFavorites() {
        bottomNavigation.selectedItemId = R.id.nav_favorites
        showFragment(FavoritesFragment())
    }

    fun showSeatSelection(event: Event) {
        val seatFragment = SeatSelectionFragment().apply {
            arguments = Bundle().apply {
                putString("eventTitle", event.title)
                putString("eventDate", event.eventDate)
                putString("eventTime", event.eventTime)
                putDouble("eventPrice", event.price)
            }
        }

        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, seatFragment)
            .addToBackStack("seat_selection")
            .commit()
    }

    fun showPayment(eventTitle: String, eventDate: String, eventTime: String, selectedSeats: ArrayList<String>, totalPrice: Double) {
        val paymentFragment = PaymentFragment().apply {
            arguments = Bundle().apply {
                putString("eventTitle", eventTitle)
                putString("eventDate", eventDate)
                putString("eventTime", eventTime)
                putStringArrayList("selectedSeats", selectedSeats)
                putDouble("totalPrice", totalPrice)
            }
        }

        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, paymentFragment)
            .addToBackStack("payment")
            .commit()
    }

    fun navigateToTicketsAfterPayment(eventTitle: String, selectedSeats: ArrayList<String>, totalPrice: Double) {
        // Показываем уведомление о успешной покупке
        notificationManager.showPurchaseConfirmation(
            eventTitle,
            selectedSeats,
            totalPrice
        )

        supportFragmentManager.popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE)
        bottomNavigation.selectedItemId = R.id.nav_tickets
        val ticketsFragment = TicketsFragment().apply {
            arguments = Bundle().apply {
                putBoolean("showSuccessMessage", true)
            }
        }
        showFragment(ticketsFragment)

        // Обновляем бейдж уведомлений
        updateNotificationBadge()
    }

    fun navigateBack() {
        if (!supportFragmentManager.popBackStackImmediate()) {
            navigateToEvents()
        }
    }

    // 🔥 ИСПРАВЛЕННЫЙ МЕТОД: Упрощенная обработка кнопки "Назад"
    override fun onBackPressed() {
        val currentFragment = supportFragmentManager.findFragmentById(R.id.fragment_container)

        when (currentFragment) {
            is HelpFragment -> {
                // Для HelpFragment используем стандартную навигацию
                if (supportFragmentManager.backStackEntryCount > 0) {
                    supportFragmentManager.popBackStack()
                } else {
                    navigateToEvents()
                }
            }
            is ProfileFragment -> {
                // Для ProfileFragment возвращаемся на предыдущий экран
                if (supportFragmentManager.backStackEntryCount > 0) {
                    supportFragmentManager.popBackStack()
                } else {
                    // Если нет back stack, возвращаемся к выбранному пункту меню
                    when (bottomNavigation.selectedItemId) {
                        R.id.nav_events -> showFragment(EventsFragment())
                        R.id.nav_tickets -> showFragment(TicketsFragment())
                        R.id.nav_favorites -> showFragment(FavoritesFragment())
                        R.id.nav_help -> showFragment(HelpFragment())
                        else -> navigateToEvents()
                    }
                }
            }
            else -> {
                // Стандартное поведение для других фрагментов
                if (supportFragmentManager.backStackEntryCount > 0) {
                    supportFragmentManager.popBackStack()
                } else {
                    // Если на главном экране - стандартное поведение Android
                    super.onBackPressed()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Обновляем бейдж при возвращении в приложение
        updateNotificationBadge()

        // 🔥 СИНХРОНИЗИРУЕМ БОНУСЫ ПРИ ВОЗВРАЩЕНИИ В ПРИЛОЖЕНИЕ
        if (authManager.isLoggedIn()) {
            CoroutineScope(Dispatchers.Main).launch {
                try {
                    println("🔄 [APP] Syncing bonuses on resume")
                    authManager.autoSyncBonusesIfNeeded()
                } catch (e: Exception) {
                    println("❌ [APP] Error syncing bonuses on resume: ${e.message}")
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Обрабатываем новые интенты (например, из уведомлений)
        handleNotificationIntent(intent)
    }
}