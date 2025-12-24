package com.example.bus2.api

data class Category(
    val id: Int,
    val name: String,
    val emoji: String,
    var isSelected: Boolean = false
)