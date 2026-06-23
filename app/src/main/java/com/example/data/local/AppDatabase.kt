package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [IngredientEntity::class, FoodWasteStatEntity::class, UnlockedAchievementEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ingredientDao(): IngredientDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "fridge_database"
                )
                    .addCallback(AppDatabaseCallback(scope))
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class AppDatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    populateDatabase(database.ingredientDao())
                }
            }
        }

        suspend fun populateDatabase(dao: IngredientDao) {
            val now = System.currentTimeMillis()
            // Add initial active ingredients
            dao.insertIngredients(listOf(
                IngredientEntity(name = "Spinach", category = "veg", purchaseDate = now - (3 * 24 * 3600 * 1000L), estimatedExpirationDays = 5, confidence = 100), // 2 days left
                IngredientEntity(name = "Milk", category = "dairy", purchaseDate = now - (6 * 24 * 3600 * 1000L), estimatedExpirationDays = 7, confidence = 100),   // 1 day left
                IngredientEntity(name = "Eggs", category = "dairy", purchaseDate = now - (2 * 24 * 3600 * 1000L), estimatedExpirationDays = 21, confidence = 100), // 19 days left
                IngredientEntity(name = "Tomato", category = "veg", purchaseDate = now - (1 * 24 * 3600 * 1000L), estimatedExpirationDays = 7, confidence = 100),  // 6 days left
                IngredientEntity(name = "Cheese", category = "dairy", purchaseDate = now - (3 * 24 * 3600 * 1000L), estimatedExpirationDays = 14, confidence = 100) // 11 days left
            ))

            // Add default stats
            dao.insertStat(FoodWasteStatEntity("items_saved", 7.0))
            dao.insertStat(FoodWasteStatEntity("waste_prevented_kg", 4.5))
            dao.insertStat(FoodWasteStatEntity("money_saved_usd", 22.0))
            dao.insertStat(FoodWasteStatEntity("streak_days", 3.0))

            // Add starting achievement
            dao.insertAchievement(UnlockedAchievementEntity(
                achievementId = "first_rescue",
                title = "First Rescue",
                description = "Saved your first ingredient package from going to waste!",
                iconName = "ic_eco"
            ))
        }
    }
}
