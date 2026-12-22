package com.example.fashionfitai

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WardrobeDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClothing(item: WardrobeEntity): Long

    @Delete
    suspend fun deleteClothing(item: WardrobeEntity)

    @Query("SELECT * FROM wardrobe_items ORDER BY dateAdded DESC")
    fun getAllClothes(): Flow<List<WardrobeEntity>>

    @Query("SELECT * FROM wardrobe_items WHERE id = :itemId")
    suspend fun getClothingById(itemId: Int): WardrobeEntity?

    @Query("UPDATE wardrobe_items SET isFavorite = :favorite WHERE id = :itemId")
    suspend fun updateFavorite(itemId: Int, favorite: Boolean)

    @Query("UPDATE wardrobe_items SET name = :newName WHERE id = :itemId")
    suspend fun updateName(itemId: Int, newName: String)

    @Query("DELETE FROM wardrobe_items WHERE id = :itemId")
    suspend fun deleteById(itemId: Int)

    @Query("DELETE FROM wardrobe_items")
    suspend fun deleteAllClothes()
}
