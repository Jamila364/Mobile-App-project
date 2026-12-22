package com.example.fashionfitai

data class WardrobeItem(
    val id: String = "",
    val name: String = "",
    val category: String = "Shirt",
    val color: String = "Other",
    val season: String = "Summer",
    val imageUrl: String = "",
    val localImagePath: String = "",
    val isFavorite: Boolean = false
)

val clothingCategories = listOf(
    "Shirt",
    "T-Shirt",
    "Jeans",
    "Trousers",
    "Dress",
    "Skirt",
    "Jacket",
    "Coat",
    "Sweater",
    "Shoes",
    "Sneakers",
    "Heels",
    "Accessories"
)

val clothingColors = listOf(
    "Black",
    "White",
    "Blue",
    "Red",
    "Pink",
    "Brown",
    "Grey",
    "Green",
    "Yellow",
    "Purple",
    "Beige",
    "Other"
)

val clothingSeasons = listOf(
    "Summer",
    "Winter",
    "Spring",
    "Autumn"
)
