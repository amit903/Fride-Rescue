package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ingredients")
data class IngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val category: String, // "veg", "fruit", "dairy", "meat", "condiment", "drink", "leftover"
    val purchaseDate: Long = System.currentTimeMillis(),
    val estimatedExpirationDays: Int = 7,
    val confidence: Int = 100,
    val selectedForTonight: Boolean = false // Leftover Rescue Mode
)

@Entity(tableName = "stats")
data class FoodWasteStatEntity(
    @PrimaryKey val statKey: String, // e.g. "items_saved", "waste_prevented_kg", "money_saved_usd", "streak_days", "last_active_date"
    val statValue: Double
)

@Entity(tableName = "achievements")
data class UnlockedAchievementEntity(
    @PrimaryKey val achievementId: String, // e.g., "first_rescue", "zero_waste_hero", "fridge_master", "meal_wizard"
    val title: String,
    val description: String,
    val iconName: String, // for displaying the right icon type
    val unlockedAt: Long = System.currentTimeMillis()
)
