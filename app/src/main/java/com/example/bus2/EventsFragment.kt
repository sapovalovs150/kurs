package com.example.bus2

import android.app.DatePickerDialog
import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.bus2.api.*
import com.example.bus2.supabase.EventsRepository
import com.example.bus2.utils.FavoriteManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class EventsFragment : Fragment() {

    private lateinit var scrollView: ScrollView
    private lateinit var fixedHeader: LinearLayout
    private lateinit var categoriesContainer: LinearLayout
    private lateinit var tvCategoriesTitle: TextView
    private lateinit var etSearch: EditText
    private lateinit var btnClearSearch: ImageButton
    private lateinit var btnProfile: Button
    private lateinit var btnFilters: Button
    private lateinit var rvCategories: RecyclerView
    private lateinit var rvPopular: RecyclerView
    private lateinit var rvForYou: RecyclerView
    private lateinit var rvToday: RecyclerView
    private lateinit var searchResultsContainer: LinearLayout
    private lateinit var rvSearchResults: RecyclerView
    private lateinit var tvSearchTitle: TextView
    private lateinit var tvNoSearchResults: TextView
    private lateinit var sectionPopular: LinearLayout
    private lateinit var sectionForYou: LinearLayout
    private lateinit var sectionToday: LinearLayout
    private lateinit var btnResultsFilters: Button
    private lateinit var activeFiltersContainer: LinearLayout
    private lateinit var tvActiveFilters: TextView
    private lateinit var normalSectionsContainer: LinearLayout

    private lateinit var categoryAdapter: CategoryAdapter
    private lateinit var popularAdapter: EventCardAdapter
    private lateinit var forYouAdapter: EventCardAdapter
    private lateinit var todayAdapter: EventCardAdapter
    private lateinit var searchAdapter: EventCardAdapter
    private lateinit var favoriteManager: FavoriteManager

    private val allEvents = mutableListOf<Event>()
    private var categories = mutableListOf<Category>()

    private var isCategoriesCollapsed = false
    private var lastScrollY = 0
    private var currentSearchQuery = ""
    private var isSearchMode = false
    private var searchHandler = android.os.Handler()
    private var searchRunnable: Runnable? = null

    // Фильтры
    private var selectedDate: String? = null
    private var selectedCategoryFilter: String? = null
    private var sortOrder: String = "none" // "none", "asc", "desc"

    // 🔥 SUPABASE РЕПОЗИТОРИЙ
    private val eventsRepository = EventsRepository()
    private val coroutineScope = CoroutineScope(Dispatchers.Main)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_events, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        println("🔍 [DEBUG] EventsFragment onViewCreated started")

        favoriteManager = FavoriteManager(requireContext())
        initViews(view)
        setupCategories()
        setupProfileButton()
        setupFiltersButton()
        setupSearch()
        setupEventSections()
        setupSearchResults()
        setupScrollAnimation()

        // 🔧 ТЕСТИРУЕМ ПОДКЛЮЧЕНИЕ ПЕРЕД ЗАГРУЗКОЙ ДАННЫХ
        coroutineScope.launch {
            try {
                val testResult = eventsRepository.testConnection()
                println("🔍 [DEBUG] Connection test result: $testResult")

                // Показываем результат теста пользователю
                if (isAdded) {
                    requireActivity().runOnUiThread {
                        Toast.makeText(requireContext(), "Тест подключения: $testResult", Toast.LENGTH_LONG).show()
                    }
                }

                // После теста загружаем данные
                loadEventsFromSupabase()
            } catch (e: Exception) {
                println("🔍 [DEBUG] Connection test failed: ${e.message}")
                if (isAdded) {
                    requireActivity().runOnUiThread {
                        Toast.makeText(requireContext(), "Ошибка подключения: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    private fun initViews(view: View) {
        scrollView = view.findViewById(R.id.scrollView)
        fixedHeader = view.findViewById(R.id.fixedHeader)
        categoriesContainer = view.findViewById(R.id.categoriesContainer)
        tvCategoriesTitle = view.findViewById(R.id.tvCategoriesTitle)
        etSearch = view.findViewById(R.id.etSearch)
        btnClearSearch = view.findViewById(R.id.btnClearSearch)
        btnProfile = view.findViewById(R.id.btnProfile)
        btnFilters = view.findViewById(R.id.btnFilters)
        rvCategories = view.findViewById(R.id.rvCategories)
        rvPopular = view.findViewById(R.id.rvPopular)
        rvForYou = view.findViewById(R.id.rvForYou)
        rvToday = view.findViewById(R.id.rvToday)
        searchResultsContainer = view.findViewById(R.id.searchResultsContainer)
        rvSearchResults = view.findViewById(R.id.rvSearchResults)
        tvSearchTitle = view.findViewById(R.id.tvSearchTitle)
        tvNoSearchResults = view.findViewById(R.id.tvNoSearchResults)
        sectionPopular = view.findViewById(R.id.sectionPopular)
        sectionForYou = view.findViewById(R.id.sectionForYou)
        sectionToday = view.findViewById(R.id.sectionToday)
        btnResultsFilters = view.findViewById(R.id.btnResultsFilters)
        activeFiltersContainer = view.findViewById(R.id.activeFiltersContainer)
        tvActiveFilters = view.findViewById(R.id.tvActiveFilters)
        normalSectionsContainer = view.findViewById(R.id.normalSectionsContainer)
    }

    // 🔥 ЗАГРУЗКА ИЗ SUPABASE С ДЕТАЛЬНЫМ ЛОГИРОВАНИЕМ
    private fun loadEventsFromSupabase() {
        println("🔍 [DEBUG] loadEventsFromSupabase called")

        coroutineScope.launch {
            try {
                showLoading(true)
                println("🔍 [DEBUG] Fetching events from Supabase...")

                val result = eventsRepository.getAllEvents()
                println("🔍 [DEBUG] Repository result - Error: ${result.error}, Data count: ${result.data.size}")

                if (result.error == null) {
                    allEvents.clear()
                    allEvents.addAll(result.data)
                    println("🔍 [DEBUG] Loaded ${allEvents.size} events into UI")

                    // Логируем первые 2 события для проверки
                    allEvents.take(2).forEachIndexed { index, event ->
                        println("🔍 [DEBUG] UI Event $index: '${event.title}' (${event.category})")
                    }

                    if (isAdded) {
                        filterEventsBySelectedCategory()
                        showLoading(false)

                        if (allEvents.isEmpty()) {
                            println("🔍 [DEBUG] No events found in database")
                            showNoEventsMessage()
                        } else {
                            println("🔍 [DEBUG] Successfully loaded ${allEvents.size} events")
                            requireActivity().runOnUiThread {
                                Toast.makeText(requireContext(), "Загружено мероприятий: ${allEvents.size}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                } else {
                    showLoading(false)
                    println("🔍 [DEBUG] Error loading events: ${result.error}")
                    showError("Ошибка загрузки: ${result.error}")
                }
            } catch (e: Exception) {
                e.printStackTrace()
                showLoading(false)
                println("🔍 [DEBUG] Exception in loadEventsFromSupabase: ${e.message}")
                showError("Исключение: ${e.message}")
            }
        }
    }

    // 🔥 ПОКАЗАТЬ/СКРЫТЬ ЗАГРРУЗКУ С ПРОВЕРКОЙ isAdded
    private fun showLoading(show: Boolean) {
        println("🔍 [DEBUG] showLoading: $show")
        if (!isAdded) return

        if (show) {
            requireActivity().runOnUiThread {
                Toast.makeText(requireContext(), "Загрузка мероприятий...", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // 🔥 СООБЩЕНИЕ ОБ ОШИБКЕ С ПРОВЕРКОЙ isAdded
    private fun showError(message: String) {
        println("🔍 [DEBUG] showError: $message")
        if (!isAdded) return

        requireActivity().runOnUiThread {
            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
            // Показываем пустые секции
            popularAdapter.updateEvents(emptyList())
            forYouAdapter.updateEvents(emptyList())
            todayAdapter.updateEvents(emptyList())
            searchAdapter.updateEvents(emptyList())

            sectionPopular.visibility = View.GONE
            sectionForYou.visibility = View.GONE
            sectionToday.visibility = View.GONE
        }
    }

    // 🔥 СООБЩЕНИЕ ЕСЛИ НЕТ СОБЫТИЙ
    private fun showNoEventsMessage() {
        println("🔍 [DEBUG] showNoEventsMessage")
        if (!isAdded) return

        requireActivity().runOnUiThread {
            Toast.makeText(requireContext(), "Нет доступных мероприятий", Toast.LENGTH_LONG).show()
        }
    }

    // 🔥 ОБНОВЛЕНИЕ ПОИСКА ДЛЯ SUPABASE
    private fun performSearch(query: String) {
        println("🔍 [DEBUG] performSearch: '$query', isSearchMode: $isSearchMode")

        currentSearchQuery = query
        isSearchMode = query.isNotEmpty() || hasActiveFilters()

        btnClearSearch.visibility = if (isSearchMode) View.VISIBLE else View.GONE
        btnFilters.visibility = if (isSearchMode) View.VISIBLE else View.GONE

        if (isSearchMode) {
            searchEventsFromSupabase(query)
        } else {
            showRegularSections()
        }
    }

    // 🔥 ПОИСК ИЗ SUPABASE
    private fun searchEventsFromSupabase(query: String) {
        println("🔍 [DEBUG] searchEventsFromSupabase: '$query'")

        coroutineScope.launch {
            try {
                val selectedCategory = categoryAdapter.getSelectedCategory()
                val categoryName = if (selectedCategory?.name == "Все события") null else selectedCategory?.name
                println("🔍 [DEBUG] Search params - category: '$categoryName', date: '$selectedDate'")

                val result = eventsRepository.searchEvents(
                    query = query,
                    category = categoryName,
                    date = selectedDate
                )

                println("🔍 [DEBUG] Search result - Error: ${result.error}, Found: ${result.data.size}")

                if (result.error == null) {
                    showSearchResults(result.data)
                } else {
                    showSearchResults(emptyList())
                    if (isAdded) {
                        Toast.makeText(requireContext(), "Ошибка поиска: ${result.error}", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                showSearchResults(emptyList())
                if (isAdded) {
                    Toast.makeText(requireContext(), "Ошибка сети при поиске: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // 🔥 ПОКАЗ РЕЗУЛЬТАТОВ ПОИСКА
    private fun showSearchResults(events: List<Event>) {
        println("🔍 [DEBUG] showSearchResults: ${events.size} events")

        if (!isAdded) return

        requireActivity().runOnUiThread {
            // Скрываем обычные секции
            normalSectionsContainer.visibility = View.GONE

            // Показываем контейнер поиска
            searchResultsContainer.visibility = View.VISIBLE

            val searchText = if (currentSearchQuery.isNotEmpty()) " по запросу \"$currentSearchQuery\"" else ""
            val categoryText = if (categoryAdapter.getSelectedCategory()?.name != "Все события")
                " в категории \"${categoryAdapter.getSelectedCategory()?.name}\"" else ""

            tvSearchTitle.text = "Результаты поиска$searchText$categoryText"

            if (events.isNotEmpty()) {
                rvSearchResults.visibility = View.VISIBLE
                tvNoSearchResults.visibility = View.GONE
                searchAdapter.updateEvents(events)
                println("🔍 [DEBUG] Showing ${events.size} search results")
            } else {
                rvSearchResults.visibility = View.GONE
                tvNoSearchResults.visibility = View.VISIBLE
                tvNoSearchResults.text = "Ничего не найдено$searchText$categoryText"
                println("🔍 [DEBUG] No search results found")
            }

            scrollView.post {
                scrollView.smoothScrollTo(0, searchResultsContainer.top)
            }
        }
    }

    // ... ОСТАЛЬНЫЕ МЕТОДЫ БЕЗ ИЗМЕНЕНИЙ (setupCategories, setupProfileButton, и т.д.)
    // Сохраняем всю существующую логику UI

    private fun setupCategories() {
        categories = mutableListOf(
            Category(1, "Все события", "🎯", true),
            Category(2, "Спорт", "⚽"),
            Category(3, "Музыка", "🎵"),
            Category(4, "Кино", "🎬"),
            Category(5, "Театр", "🎭"),
            Category(6, "Стендап", "🎤"),
            Category(7, "Детям", "🧸"),
            Category(8, "Выставки", "🖼️")
        )

        val layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        rvCategories.layoutManager = layoutManager

        categoryAdapter = CategoryAdapter(categories) { category ->
            onCategorySelected(category)
        }
        rvCategories.adapter = categoryAdapter

        rvCategories.post {
            val middle = Integer.MAX_VALUE / 2
            val startPosition = middle - middle % categories.size
            rvCategories.scrollToPosition(startPosition)
        }
    }

    private fun setupProfileButton() {
        btnProfile.setOnClickListener {
            (requireActivity() as? MainActivity)?.navigateToProfile()
        }
    }

    private fun setupFiltersButton() {
        btnFilters.setOnClickListener {
            showFiltersDialog()
        }

        btnResultsFilters.setOnClickListener {
            showFiltersDialog()
        }
    }

    private fun setupSearch() {
        etSearch.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus && etSearch.text.isNotEmpty()) {
                searchEventsFromSupabase(etSearch.text.toString())
            }
        }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchRunnable?.let { searchHandler.removeCallbacks(it) }
                searchRunnable = Runnable {
                    val query = s?.toString()?.trim() ?: ""
                    performSearch(query)
                }
                searchHandler.postDelayed(searchRunnable!!, 500)
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnClearSearch.setOnClickListener {
            etSearch.text.clear()
            performSearch("")
            hideKeyboard()
        }

        etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
                val query = etSearch.text.toString().trim()
                performSearch(query)
                hideKeyboard()
                true
            } else {
                false
            }
        }
    }

    private fun showFiltersDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_filters, null)
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        val radioGroupSort = dialogView.findViewById<RadioGroup>(R.id.radioGroupSort)
        val btnSelectDate = dialogView.findViewById<Button>(R.id.btnSelectDate)
        val tvSelectedDate = dialogView.findViewById<TextView>(R.id.tvSelectedDate)
        val spinnerCategoryFilter = dialogView.findViewById<Spinner>(R.id.spinnerCategoryFilter)
        val btnApply = dialogView.findViewById<Button>(R.id.btnApplyDialogFilters)
        val btnClear = dialogView.findViewById<Button>(R.id.btnClearDialogFilters)

        when (sortOrder) {
            "asc" -> radioGroupSort.check(R.id.radioPriceAsc)
            "desc" -> radioGroupSort.check(R.id.radioPriceDesc)
            else -> radioGroupSort.check(R.id.radioNoSort)
        }

        tvSelectedDate.text = selectedDate?.let {
            SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(
                SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(it)!!
            )
        } ?: "Дата не выбрана"

        val categoryNames = categories.map { it.name }.toMutableList()
        categoryNames.add(0, "Все категории")
        val categoryAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, categoryNames)
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCategoryFilter.adapter = categoryAdapter

        val selectedCategoryPosition = categoryNames.indexOf(selectedCategoryFilter ?: "Все категории")
        if (selectedCategoryPosition != -1) {
            spinnerCategoryFilter.setSelection(selectedCategoryPosition)
        }

        btnSelectDate.setOnClickListener {
            showDatePickerDialog { date ->
                selectedDate = date
                tvSelectedDate.text = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(
                    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(date)!!
                )
            }
        }

        btnApply.setOnClickListener {
            sortOrder = when (radioGroupSort.checkedRadioButtonId) {
                R.id.radioPriceAsc -> "asc"
                R.id.radioPriceDesc -> "desc"
                else -> "none"
            }

            selectedCategoryFilter = if (spinnerCategoryFilter.selectedItemPosition == 0) {
                null
            } else {
                spinnerCategoryFilter.selectedItem as String
            }

            dialog.dismiss()
            applyFilters()
        }

        btnClear.setOnClickListener {
            selectedDate = null
            selectedCategoryFilter = null
            sortOrder = "none"
            dialog.dismiss()
            clearFilters()
        }

        dialog.show()
    }

    private fun showDatePickerDialog(onDateSelected: (String) -> Unit) {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val datePicker = DatePickerDialog(requireContext(), { _, selectedYear, selectedMonth, selectedDay ->
            val selectedCalendar = Calendar.getInstance()
            selectedCalendar.set(selectedYear, selectedMonth, selectedDay)
            val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(selectedCalendar.time)
            onDateSelected(date)
        }, year, month, day)

        datePicker.datePicker.minDate = System.currentTimeMillis() - 1000
        datePicker.show()
    }

    private fun applyFilters() {
        updateActiveFiltersDisplay()
        performSearch(currentSearchQuery)
    }

    private fun clearFilters() {
        selectedDate = null
        selectedCategoryFilter = null
        sortOrder = "none"
        updateActiveFiltersDisplay()
        performSearch(currentSearchQuery)
    }

    private fun updateActiveFiltersDisplay() {
        val activeFilters = mutableListOf<String>()

        if (selectedDate != null) {
            activeFilters.add("дата: ${SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(
                SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(selectedDate!!)!!
            )}")
        }

        if (selectedCategoryFilter != null) {
            activeFilters.add("категория: $selectedCategoryFilter")
        }

        when (sortOrder) {
            "asc" -> activeFilters.add("сортировка: по возрастанию цены")
            "desc" -> activeFilters.add("сортировка: по убыванию цены")
        }

        if (activeFilters.isNotEmpty()) {
            activeFiltersContainer.visibility = View.VISIBLE
            tvActiveFilters.text = activeFilters.joinToString(", ")
        } else {
            activeFiltersContainer.visibility = View.GONE
        }
    }

    private fun setupEventSections() {
        popularAdapter = EventCardAdapter(emptyList(),
            { event -> onBookClick(event) },
            { event, isFavorite -> onFavoriteClick(event, isFavorite) },
            { event -> favoriteManager.isFavorite(event.eventId) }
        )
        rvPopular.layoutManager = GridLayoutManager(requireContext(), 2)
        rvPopular.adapter = popularAdapter

        forYouAdapter = EventCardAdapter(emptyList(),
            { event -> onBookClick(event) },
            { event, isFavorite -> onFavoriteClick(event, isFavorite) },
            { event -> favoriteManager.isFavorite(event.eventId) }
        )
        rvForYou.layoutManager = GridLayoutManager(requireContext(), 2)
        rvForYou.adapter = forYouAdapter

        todayAdapter = EventCardAdapter(emptyList(),
            { event -> onBookClick(event) },
            { event, isFavorite -> onFavoriteClick(event, isFavorite) },
            { event -> favoriteManager.isFavorite(event.eventId) }
        )
        rvToday.layoutManager = GridLayoutManager(requireContext(), 2)
        rvToday.adapter = todayAdapter
    }

    private fun setupSearchResults() {
        searchAdapter = EventCardAdapter(emptyList(),
            { event -> onBookClick(event) },
            { event, isFavorite -> onFavoriteClick(event, isFavorite) },
            { event -> favoriteManager.isFavorite(event.eventId) }
        )
        rvSearchResults.layoutManager = GridLayoutManager(requireContext(), 2)
        rvSearchResults.adapter = searchAdapter
    }

    private fun setupScrollAnimation() {
        scrollView.viewTreeObserver.addOnScrollChangedListener {
            val scrollY = scrollView.scrollY
            val scrollThreshold = 50

            val isScrollingDown = scrollY > lastScrollY
            lastScrollY = scrollY

            if (scrollY > scrollThreshold && !isCategoriesCollapsed && isScrollingDown && !isSearchMode) {
                collapseCategoriesSmoothly()
            } else if (scrollY <= scrollThreshold && isCategoriesCollapsed && !isScrollingDown && !isSearchMode) {
                expandCategoriesSmoothly()
            }
        }
    }

    private fun collapseCategoriesSmoothly() {
        if (!isCategoriesCollapsed) {
            isCategoriesCollapsed = true
            animateCategoryItems(true)
        }
    }

    private fun expandCategoriesSmoothly() {
        if (isCategoriesCollapsed) {
            isCategoriesCollapsed = false
            animateCategoryItems(false)
        }
    }

    private fun animateCategoryItems(collapse: Boolean) {
        for (i in 0 until rvCategories.childCount) {
            val child = rvCategories.getChildAt(i)
            val categoryName = child.findViewById<TextView>(R.id.tvCategoryName)
            val categoryLayout = child.findViewById<LinearLayout>(R.id.categoryItemLayout)

            if (collapse) {
                categoryName.animate()
                    .alpha(0f)
                    .scaleX(0.8f)
                    .scaleY(0.8f)
                    .setDuration(300)
                    .withEndAction {
                        categoryName.visibility = View.GONE
                    }
                    .start()

                categoryLayout.animate()
                    .scaleX(0.9f)
                    .scaleY(0.9f)
                    .setDuration(300)
                    .start()

            } else {
                categoryName.visibility = View.VISIBLE
                categoryName.alpha = 0f
                categoryName.scaleX = 0.8f
                categoryName.scaleY = 0.8f

                categoryName.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(300)
                    .start()

                categoryLayout.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(300)
                    .start()
            }
        }

        if (collapse) {
            categoriesContainer.animate()
                .translationY(-8f)
                .setDuration(300)
                .start()
        } else {
            categoriesContainer.animate()
                .translationY(0f)
                .setDuration(300)
                .start()
        }
    }

    private fun onCategorySelected(category: Category) {
        val position = categories.indexOfFirst { it.name == category.name }
        if (position != -1) {
            categoryAdapter.selectCategory(position)
        }

        filterEventsBySelectedCategory()

        if (isSearchMode) {
            performSearch(currentSearchQuery)
        }
    }

    private fun filterEventsBySelectedCategory() {
        val selectedCategory = categoryAdapter.getSelectedCategory()
        val categoryName = selectedCategory?.name ?: "Все события"

        val filteredEvents = if (categoryName == "Все события") {
            allEvents
        } else {
            allEvents.filter { it.category == categoryName }
        }

        val popularEvents = filteredEvents.take(4)
        val forYouEvents = filteredEvents.drop(4).take(4)
        val todayEvents = getTodayEvents(filteredEvents)

        popularAdapter.updateEvents(popularEvents)
        forYouAdapter.updateEvents(forYouEvents)
        todayAdapter.updateEvents(todayEvents)

        updateSectionVisibility(sectionPopular, popularEvents, "🔥 Популярные")
        updateSectionVisibility(sectionForYou, forYouEvents, "⭐ Для вас")
        updateSectionVisibility(sectionToday, todayEvents, "🕒 Только сегодня!")
    }

    private fun getTodayEvents(events: List<Event>): List<Event> {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        return events.filter { it.eventDate == today }
    }

    private fun updateSectionVisibility(section: LinearLayout, events: List<Event>, sectionName: String) {
        section.visibility = if (events.isEmpty()) View.GONE else View.VISIBLE
        val titleView = section.getChildAt(0) as? TextView
        titleView?.text = sectionName
    }

    private fun hasActiveFilters(): Boolean {
        return selectedDate != null || selectedCategoryFilter != null || sortOrder != "none"
    }

    private fun filterEventsWithFilters(query: String, category: String? = null): List<Event> {
        return allEvents.filter { event ->
            val matchesSearch = query.isEmpty() ||
                    event.title.contains(query, ignoreCase = true) ||
                    event.venue.contains(query, ignoreCase = true) ||
                    event.category.contains(query, ignoreCase = true)

            val matchesCategory = category == null || event.category == category
            val matchesCategoryFilter = selectedCategoryFilter == null || event.category == selectedCategoryFilter
            val matchesDate = selectedDate == null || event.eventDate == selectedDate

            matchesSearch && matchesCategory && matchesCategoryFilter && matchesDate
        }
    }

    private fun sortEvents(events: List<Event>): List<Event> {
        return when (sortOrder) {
            "asc" -> events.sortedBy { it.price }
            "desc" -> events.sortedByDescending { it.price }
            else -> events
        }
    }

    private fun showRegularSections() {
        normalSectionsContainer.visibility = View.VISIBLE
        searchResultsContainer.visibility = View.GONE
        filterEventsBySelectedCategory()
        scrollView.post {
            scrollView.smoothScrollTo(0, 0)
        }
    }

    private fun hideKeyboard() {
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        imm.hideSoftInputFromWindow(etSearch.windowToken, 0)
    }

    private fun onFavoriteClick(event: Event, isFavorite: Boolean) {
        if (isFavorite) {
            favoriteManager.addToFavorites(event.eventId)
            Toast.makeText(requireContext(), "Добавлено в избранное", Toast.LENGTH_SHORT).show()
        } else {
            favoriteManager.removeFromFavorites(event.eventId)
            Toast.makeText(requireContext(), "Удалено из избранного", Toast.LENGTH_SHORT).show()
        }
    }

    private fun onBookClick(event: Event) {
        if (!isUserLoggedIn()) {
            showLoginRequiredDialog(event)
        } else {
            showSeatSelection(event)
        }
    }

    // 🔥 ИСПРАВЛЕННЫЙ МЕТОД - УБРАЛ ClassCastException
    private fun isUserLoggedIn(): Boolean {
        val sharedPreferences = requireContext().getSharedPreferences("user_prefs", Context.MODE_PRIVATE)

        // 🔥 ИСПРАВЛЕНИЕ: Проверяем строковый ID вместо целочисленного
        val userId = sharedPreferences.getString("user_id", "")
        val isLoggedIn = sharedPreferences.getBoolean("is_logged_in", false)

        println("🔐 [AUTH CHECK] User ID: '$userId', isLoggedIn: $isLoggedIn")

        // 🔥 ИСПРАВЛЕНИЕ: Проверяем что userId не пустой и isLoggedIn = true
        return isLoggedIn && userId?.isNotEmpty() == true
    }

    private fun showLoginRequiredDialog(event: Event) {
        val builder = android.app.AlertDialog.Builder(requireContext())
        builder.setTitle("Требуется авторизация")
        builder.setMessage("Для покупки билетов необходимо войти в аккаунт или зарегистрироваться")

        builder.setPositiveButton("Войти / Зарегистрироваться") { dialog, which ->
            (requireActivity() as? MainActivity)?.navigateToProfile()
        }

        builder.setNegativeButton("Отмена") { dialog, which ->
            dialog.dismiss()
        }

        builder.show()
    }

    private fun showSeatSelection(event: Event) {
        (requireActivity() as? MainActivity)?.showSeatSelection(event)
    }

    override fun onResume() {
        super.onResume()
        println("🔍 [DEBUG] EventsFragment onResume - reloading data")
        // 🔥 ОБНОВЛЯЕМ ИЗ SUPABASE
        loadEventsFromSupabase()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        searchRunnable?.let { searchHandler.removeCallbacks(it) }
    }
}