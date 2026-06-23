package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface IngredientDao {
    // --- Ingredients ---
    @Query("SELECT * FROM ingredients ORDER BY purchaseDate DESC")
    fun getAllIngredientsFlow(): Flow<List<IngredientEntity>>

    @Query("SELECT * FROM ingredients")
    suspend fun getAllIngredients(): List<IngredientEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIngredient(ingredient: IngredientEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIngredients(ingredients: List<IngredientEntity>)

    @Update
    suspend fun updateIngredient(ingredient: IngredientEntity)

    @Delete
    suspend fun deleteIngredient(ingredient: IngredientEntity)

    @Query("DELETE FROM ingredients WHERE id = :id")
    suspend fun deleteIngredientById(id: Int)

    @Query("DELETE FROM ingredients")
    suspend fun clearAllIngredients()

    // --- Stats ---
    @Query("SELECT * FROM stats")
    fun getAllStatsFlow(): Flow<List<FoodWasteStatEntity>>

    @Query("SELECT * FROM stats WHERE statKey = :key LIMIT 1")
    suspend fun getStat(key: String): FoodWasteStatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStat(stat: FoodWasteStatEntity)

    // --- Achievements ---
    @Query("SELECT * FROM achievements ORDER BY unlockedAt DESC")
    fun getAllAchievementsFlow(): Flow<List<UnlockedAchievementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAchievement(achievement: UnlockedAchievementEntity)
}
