
package com.example.fashionfitai

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [WardrobeEntity::class],
    version = 1,
    exportSchema = false
)
abstract class FashionFitDatabase : RoomDatabase() {

    abstract fun wardrobeDao(): WardrobeDao

    companion object {

        @Volatile
        private var INSTANCE: FashionFitDatabase? = null

        fun getDatabase(context: Context): FashionFitDatabase {

            return INSTANCE ?: synchronized(this) {

                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    FashionFitDatabase::class.java,
                    "fashionfit_database"
                ).build()

                INSTANCE = instance
                instance
            }
        }
    }
}
