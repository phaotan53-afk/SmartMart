package com.example.smartmart.model

data class Category(
    val categoryId: Int,
    val categoryName: String,
    val description: String? = null
)