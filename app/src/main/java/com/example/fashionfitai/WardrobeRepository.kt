package com.example.fashionfitai

import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import java.util.UUID

class WardrobeRepository {

    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()

    private fun userId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in first.")
    }

    private fun wardrobeCollection() =
        firestore.collection("users")
            .document(userId())
            .collection("wardrobe")

    suspend fun addClothing(
        name: String,
        category: String,
        color: String,
        season: String,
        imageUri: Uri?
    ): String {

        require(name.isNotBlank()) {
            "Clothing name is required."
        }

        val uid = userId()
        val itemId = UUID.randomUUID().toString()

        var imageUrl = ""

        if (imageUri != null) {
            val imageRef = storage.reference
                .child("users/$uid/wardrobe/$itemId.jpg")

            imageRef.putFile(imageUri).await()
            imageUrl = imageRef.downloadUrl.await().toString()
        }

        val item = hashMapOf(
            "id" to itemId,
            "name" to name.trim(),
            "category" to category,
            "color" to color,
            "season" to season,
            "imageUrl" to imageUrl,
            "isFavorite" to false,
            "createdAt" to System.currentTimeMillis()
        )

        wardrobeCollection()
            .document(itemId)
            .set(item)
            .await()

        return itemId
    }

    suspend fun getWardrobe(): List<WardrobeItem> {

        val snapshot = wardrobeCollection()
            .get()
            .await()

        return snapshot.documents.mapNotNull { document ->

            document.toObject(WardrobeItem::class.java)
                ?.copy(id = document.id)
        }
    }

    suspend fun deleteClothing(item: WardrobeItem) {

        wardrobeCollection()
            .document(item.id)
            .delete()
            .await()

        if (item.imageUrl.isNotBlank()) {
            try {
                storage.getReferenceFromUrl(item.imageUrl)
                    .delete()
                    .await()
            } catch (_: Exception) {
                // Metadata is already deleted.
            }
        }
    }

    suspend fun updateFavorite(
        itemId: String,
        favorite: Boolean
    ) {

        wardrobeCollection()
            .document(itemId)
            .update("isFavorite", favorite)
            .await()
    }

    suspend fun updateClothing(
        item: WardrobeItem
    ) {

        wardrobeCollection()
            .document(item.id)
            .set(
                mapOf(
                    "name" to item.name,
                    "category" to item.category,
                    "color" to item.color,
                    "season" to item.season,
                    "imageUrl" to item.imageUrl,
                    "isFavorite" to item.isFavorite
                ),
                SetOptions.merge()
            )
            .await()
    }
}
