
package com.example.fashionfitai

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wardrobe_items")
data class WardrobeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val category: String,
    val color: String,
    val season: String,
    val localImagePath: String = "",
    val isFavorite: Boolean = false,
    val dateAdded: Long = System.currentTimeMillis()
)
