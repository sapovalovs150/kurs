package com.example.bus2

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.bus2.api.Event
import com.example.bus2.supabase.EventsRepository
import com.example.bus2.supabase.FavoritesRepository
import com.example.bus2.utils.FavoriteManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FavoritesFragment : Fragment() {

    private lateinit var rvFavorites: RecyclerView
    private lateinit var tvEmptyFavorites: TextView
    private lateinit var tvLoading: TextView
    private lateinit var favoritesAdapter: EventCardAdapter
    private lateinit var favoriteManager: FavoriteManager
    private lateinit var eventsRepository: EventsRepository
    private lateinit var favoritesRepository: FavoritesRepository

    private val favoriteEvents = mutableListOf<Event>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_favorites, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        favoriteManager = FavoriteManager(requireContext())
        eventsRepository = EventsRepository()
        favoritesRepository = FavoritesRepository(requireContext())
        initViews(view)
        setupFavorites()
        loadFavorites()
    }

    private fun initViews(view: View) {
        rvFavorites = view.findViewById(R.id.rvFavorites)
        tvEmptyFavorites = view.findViewById(R.id.tvEmptyFavorites)
        tvLoading = view.findViewById(R.id.tvLoading)
    }

    private fun setupFavorites() {
        favoritesAdapter = EventCardAdapter(emptyList(),
            { event -> onBookClick(event) },
            { event, isFavorite -> onFavoriteClick(event, isFavorite) },
            { event -> favoriteManager.isFavorite(event.eventId) }
        )
        rvFavorites.layoutManager = GridLayoutManager(requireContext(), 2)
        rvFavorites.adapter = favoritesAdapter
    }

    private fun loadFavorites() {
        showLoading(true)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                println("🔄 [FAVORITES] Loading favorites...")

                // 🔥 ВСЕГДА ИСПОЛЬЗУЕМ ЛОКАЛЬНЫЙ КЭШ КАК ОСНОВНОЙ ИСТОЧНИК
                val localFavoriteIds = favoriteManager.getFavorites()
                println("📊 [FAVORITES] Local favorite IDs: $localFavoriteIds")

                if (localFavoriteIds.isEmpty()) {
                    withContext(Dispatchers.Main) {
                        showEmptyState()
                    }
                    return@launch
                }

                // 🔥 ПРОБУЕМ СИНХРОНИЗИРОВАТЬ С SUPABASE (НО НЕ ПОЛАГАЕМСЯ НА РЕЗУЛЬТАТ)
                try {
                    favoriteManager.syncFavoritesWithSupabase()
                } catch (e: Exception) {
                    println("🔄 [FAVORITES] Sync failed, but continuing with local cache: ${e.message}")
                }

                println("📥 [FAVORITES] Loading full event data...")
                val response = eventsRepository.getAllEvents()

                if (response.error != null) {
                    println("❌ [FAVORITES] Error loading events: ${response.error}")
                    withContext(Dispatchers.Main) {
                        showErrorState("Ошибка загрузки событий: ${response.error}")
                    }
                    return@launch
                }

                val allEvents = response.data
                println("✅ [FAVORITES] Loaded ${allEvents.size} events")

                // 🔥 ФИЛЬТРУЕМ СОБЫТИЯ ПО ЛОКАЛЬНОМУ КЭШУ
                favoriteEvents.clear()
                favoriteEvents.addAll(allEvents.filter { event ->
                    localFavoriteIds.contains(event.eventId)
                })

                println("🎯 [FAVORITES] Final filtered favorites: ${favoriteEvents.size} events")

                withContext(Dispatchers.Main) {
                    if (favoriteEvents.isEmpty()) {
                        showEmptyState()
                    } else {
                        showFavoritesList()
                        favoritesAdapter.updateEvents(favoriteEvents)
                    }
                }
            } catch (e: Exception) {
                println("❌ [FAVORITES] Error loading favorites: ${e.message}")
                withContext(Dispatchers.Main) {
                    showErrorState("Ошибка загрузки избранного")
                }
            }
        }
    }

    private fun showLoading(show: Boolean) {
        tvLoading.visibility = if (show) View.VISIBLE else View.GONE
        rvFavorites.visibility = if (show) View.GONE else View.VISIBLE
        tvEmptyFavorites.visibility = View.GONE
    }

    private fun showEmptyState() {
        tvLoading.visibility = View.GONE
        rvFavorites.visibility = View.GONE
        tvEmptyFavorites.visibility = View.VISIBLE
        tvEmptyFavorites.text = "В избранном пока пусто\n\nДобавляйте события, нажимая на ❤️"
    }

    private fun showErrorState(errorMessage: String) {
        tvLoading.visibility = View.GONE
        rvFavorites.visibility = View.GONE
        tvEmptyFavorites.visibility = View.VISIBLE
        tvEmptyFavorites.text = errorMessage
    }

    private fun showFavoritesList() {
        tvLoading.visibility = View.GONE
        tvEmptyFavorites.visibility = View.GONE
        rvFavorites.visibility = View.VISIBLE
    }

    private fun onBookClick(event: Event) {
        if (!isUserLoggedIn()) {
            showLoginRequiredDialog(event)
        } else {
            (requireActivity() as? MainActivity)?.showSeatSelection(event)
        }
    }

    private fun onFavoriteClick(event: Event, isFavorite: Boolean) {
        if (!isFavorite) {
            favoriteManager.removeFromFavorites(event.eventId)
            favoriteEvents.removeAll { it.eventId == event.eventId }
            favoritesAdapter.updateEvents(favoriteEvents)

            if (favoriteEvents.isEmpty()) {
                showEmptyState()
            }

            Toast.makeText(requireContext(), "Удалено из избранного", Toast.LENGTH_SHORT).show()
        }
    }

    private fun isUserLoggedIn(): Boolean {
        val sharedPreferences = requireContext().getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
        val userId = sharedPreferences.getString("user_id", "")
        val isLoggedIn = sharedPreferences.getBoolean("is_logged_in", false)
        return isLoggedIn && userId?.isNotEmpty() == true
    }

    private fun showLoginRequiredDialog(event: Event) {
        val builder = android.app.AlertDialog.Builder(requireContext())
        builder.setTitle("Требуется авторизация")
        builder.setMessage("Для покупки билетов необходимо войти в аккаунт")

        builder.setPositiveButton("Войти") { dialog, which ->
            (requireActivity() as? MainActivity)?.navigateToProfile()
        }

        builder.setNegativeButton("Отмена") { dialog, which ->
            dialog.dismiss()
        }

        builder.show()
    }

    override fun onResume() {
        super.onResume()
        println("🔄 [FAVORITES] Fragment resumed, reloading favorites...")
        loadFavorites()
    }
}