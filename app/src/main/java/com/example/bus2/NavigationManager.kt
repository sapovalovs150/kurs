package com.example.bus2.utils

import android.os.Bundle
import androidx.navigation.NavController
import com.example.bus2.R

class NavigationManager(private var navController: NavController? = null) {

    fun setNavController(navController: NavController) {
        this.navController = navController
    }

    fun navigateToEvents() {
        navController?.navigate(R.id.eventsFragment)
    }

    fun navigateToTickets() {
        navController?.navigate(R.id.ticketsFragment)
    }

    fun navigateToFavorites() {
        navController?.navigate(R.id.favoritesFragment)
    }

    fun navigateToProfile() {
        navController?.navigate(R.id.profileFragment)
    }

    fun navigateToHelp() {
        navController?.navigate(R.id.helpFragment)
    }

    fun navigateBack() {
        navController?.popBackStack()
    }

    fun clearNavController() {
        navController = null
    }

    // Базовые методы навигации без сложных действий
    fun navigateToFragment(fragmentId: Int) {
        navController?.navigate(fragmentId)
    }

    // ИСПРАВЛЕНИЕ: Добавлен импорт Bundle
    fun navigateToFragmentWithArgs(fragmentId: Int, args: Bundle?) {
        navController?.navigate(fragmentId, args)
    }
}