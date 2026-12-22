package com.example.fashionfitai

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class OfflineWardrobeRepository(
    private val dao: WardrobeDao
) {
    fun getWardrobe(): Flow<List<WardrobeItem>> {
        return dao.getAllClothes().map { items ->
            items.map { entity ->
                WardrobeItem(
                    id = entity.id.toString(),
                    name = entity.name,
                    category = entity.category,
                    color = entity.color,
                    season = entity.season,
                    localImagePath = entity.localImagePath,
                    isFavorite = entity.isFavorite
                )
            }
        }
    }

    suspend fun addClothing(item: WardrobeItem): Long {
        return dao.insertClothing(
            WardrobeEntity(
                name = item.name,
                category = item.category,
                color = item.color,
                season = item.season,
                localImagePath = item.localImagePath,
                isFavorite = item.isFavorite
            )
        )
    }

    suspend fun deleteClothing(id: Int) {
        dao.deleteById(id)
    }

    suspend fun updateFavorite(id: Int, favorite: Boolean) {
        dao.updateFavorite(id, favorite)
    }

    suspend fun updateName(id: Int, newName: String) {
        require(newName.isNotBlank()) { "Clothing name cannot be empty." }
        dao.updateName(id, newName.trim())
    }
}
