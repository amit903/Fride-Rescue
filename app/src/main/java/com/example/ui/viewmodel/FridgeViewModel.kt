package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.RecipeMatch
import com.example.data.local.AppDatabase
import com.example.data.local.IngredientEntity
import com.example.data.repository.FridgeRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class Screen {
    Landing,
    IngredientDetection,
    RecipeResults,
    RecipeDetail
}

class FridgeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: FridgeRepository
    
    // --- Database Flows ---
    val ingredients: StateFlow<List<IngredientEntity>>
    val stats: StateFlow<Map<String, Double>>
    val achievements: StateFlow<List<com.example.data.local.UnlockedAchievementEntity>>

    // --- Navigation ---
    private val _currentScreen = MutableStateFlow(Screen.Landing)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    // --- Vision Scan Volatiles ---
    private val _isVisionLoading = MutableStateFlow(false)
    val isVisionLoading: StateFlow<Boolean> = _isVisionLoading.asStateFlow()

    private val _detectedIngredients = MutableStateFlow<List<IngredientEntity>>(emptyList())
    val detectedIngredients: StateFlow<List<IngredientEntity>> = _detectedIngredients.asStateFlow()

    // --- Search & Match Mode Config ---
    val userMode = MutableStateFlow("Classic") // "Classic", "Leftover Rescue", "Lazy", "Student", "Gym"
    val customQueryInput = MutableStateFlow("")

    // --- Recipe Generation Volatiles ---
    private val _isRecipeLoading = MutableStateFlow(false)
    val isRecipeLoading: StateFlow<Boolean> = _isRecipeLoading.asStateFlow()

    private val _recipeMatches = MutableStateFlow<List<RecipeMatch>>(emptyList())
    val recipeMatches: StateFlow<List<RecipeMatch>> = _recipeMatches.asStateFlow()

    private val _selectedRecipe = MutableStateFlow<RecipeMatch?>(null)
    val selectedRecipe: StateFlow<RecipeMatch?> = _selectedRecipe.asStateFlow()

    init {
        val database = AppDatabase.getDatabase(application, viewModelScope)
        repository = FridgeRepository(database.ingredientDao())

        ingredients = repository.allIngredientsFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        stats = repository.allStatsFlow
            .map { list -> list.associate { it.statKey to it.statValue } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

        achievements = repository.allAchievementsFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    fun navigateTo(screen: Screen) {
        _currentScreen.value = screen
    }

    // --- Scan Actions ---
    fun scanFridgePhoto(bitmap: Bitmap) {
        viewModelScope.launch {
            _isVisionLoading.value = true
            navigateTo(Screen.IngredientDetection)
            try {
                val results = repository.scanIngredientsFromImage(bitmap)
                _detectedIngredients.value = results
            } catch (e: Exception) {
                _detectedIngredients.value = emptyList()
            } finally {
                _isVisionLoading.value = false
            }
        }
    }

    fun loadSimulatedPhotoScan(index: Int) {
        // High quality design pattern: let user run preset sample fridge photo scans instantly
        viewModelScope.launch {
            _isVisionLoading.value = true
            navigateTo(Screen.IngredientDetection)
            kotlinx.coroutines.delay(1200) // realistic aesthetic spinner
            
            val now = System.currentTimeMillis()
            val simulatedList = when (index) {
                1 -> listOf( // "Messy Holiday Fridge"
                    IngredientEntity(name = "Leftover Turkey", category = "leftover", purchaseDate = now - 4*24*3600*1000L, estimatedExpirationDays = 5, confidence = 95),
                    IngredientEntity(name = "Cream Cheese", category = "dairy", purchaseDate = now, estimatedExpirationDays = 14, confidence = 98),
                    IngredientEntity(name = "Cranberry Sauce", category = "condiment", purchaseDate = now - 10*24*3600*1000L, estimatedExpirationDays = 15, confidence = 89),
                    IngredientEntity(name = "Spinach", category = "veg", purchaseDate = now - 4*24*3600*1000L, estimatedExpirationDays = 5, confidence = 75), // needs confirmation!
                    IngredientEntity(name = "Greek Yogurt", category = "dairy", purchaseDate = now - 3*24*3600*1000L, estimatedExpirationDays = 7, confidence = 94)
                )
                2 -> listOf( // "Single Student Drawer"
                    IngredientEntity(name = "Eggs", category = "dairy", purchaseDate = now, estimatedExpirationDays = 15, confidence = 99),
                    IngredientEntity(name = "Tomato", category = "veg", purchaseDate = now - 6*24*3600*1000L, estimatedExpirationDays = 7, confidence = 94),
                    IngredientEntity(name = "White Bread", category = "leftover", purchaseDate = now - 3*24*3600*1000L, estimatedExpirationDays = 5, confidence = 91),
                    IngredientEntity(name = "Cheddar Cheese", category = "dairy", purchaseDate = now, estimatedExpirationDays = 21, confidence = 96)
                )
                else -> listOf( // "Healthy Gym Prep"
                    IngredientEntity(name = "Chicken Breast", category = "meat", purchaseDate = now - 2*24*3600*1000L, estimatedExpirationDays = 4, confidence = 97),
                    IngredientEntity(name = "Broccoli", category = "veg", purchaseDate = now, estimatedExpirationDays = 7, confidence = 96),
                    IngredientEntity(name = "Avocado", category = "fruit", purchaseDate = now - 5*24*3600*1000L, estimatedExpirationDays = 6, confidence = 71), // needs confirmation!
                    IngredientEntity(name = "Brown Rice", category = "leftover", purchaseDate = now - 1*24*3600*1000L, estimatedExpirationDays = 4, confidence = 92)
                )
            }
            _detectedIngredients.value = simulatedList
            _isVisionLoading.value = false
        }
    }

    // --- Edit Scanned Ingredients in Screen 2 ---
    fun updateDetectedIngredient(index: Int, updated: IngredientEntity) {
        val currentList = _detectedIngredients.value.toMutableList()
        if (index in currentList.indices) {
            currentList[index] = updated
            _detectedIngredients.value = currentList
        }
    }

    fun removeDetectedIngredient(index: Int) {
        val currentList = _detectedIngredients.value.toMutableList()
        if (index in currentList.indices) {
            currentList.removeAt(index)
            _detectedIngredients.value = currentList
        }
    }

    fun addIngredientToDetection(name: String, category: String, expiryDays: Int) {
        val newIng = IngredientEntity(
            name = name,
            category = category,
            purchaseDate = System.currentTimeMillis(),
            estimatedExpirationDays = expiryDays,
            confidence = 100
        )
        _detectedIngredients.value = _detectedIngredients.value + newIng
    }

    fun confirmAndSaveDetectedIngredients() {
        viewModelScope.launch {
            repository.insertIngredients(_detectedIngredients.value)
            _detectedIngredients.value = emptyList()
            navigateTo(Screen.Landing)
        }
    }

    // --- Direct Inventory Management ---
    fun addIngredientDirect(name: String, category: String, expiryDays: Int) {
        viewModelScope.launch {
            repository.insertIngredient(
                IngredientEntity(
                    name = name,
                    category = category,
                    purchaseDate = System.currentTimeMillis(),
                    estimatedExpirationDays = expiryDays,
                    confidence = 100
                )
            )
        }
    }

    fun toggleSelectionTonight(ingredient: IngredientEntity) {
        viewModelScope.launch {
            repository.updateIngredient(ingredient.copy(selectedForTonight = !ingredient.selectedForTonight))
        }
    }

    fun deleteIngredientDirect(ingredient: IngredientEntity) {
        viewModelScope.launch {
            repository.deleteIngredient(ingredient)
        }
    }

    fun modifyIngredientExpiry(ingredient: IngredientEntity, changeDays: Int) {
        viewModelScope.launch {
            val newDays = (ingredient.estimatedExpirationDays + changeDays).coerceAtLeast(1)
            repository.updateIngredient(ingredient.copy(estimatedExpirationDays = newDays))
        }
    }

    // --- Recipe Matching Flow ---
    fun findRecipes() {
        viewModelScope.launch {
            _isRecipeLoading.value = true
            _recipeMatches.value = emptyList()
            navigateTo(Screen.RecipeResults)
            
            try {
                // Get all active ingredients
                val activeList = ingredients.value
                val matches = repository.generateRecipes(
                    localIngredients = activeList,
                    userMode = userMode.value,
                    customQuery = customQueryInput.value
                )
                _recipeMatches.value = matches
            } catch (e: Exception) {
                _recipeMatches.value = emptyList()
            } finally {
                _isRecipeLoading.value = false
            }
        }
    }

    fun selectRecipe(recipe: RecipeMatch) {
        _selectedRecipe.value = recipe
        navigateTo(Screen.RecipeDetail)
    }

    // --- Complete Cooking: Gamify! ---
    fun completeCook(recipe: RecipeMatch) {
        viewModelScope.launch {
            // 1. Mark used ingredients as consumed (delete them, or clear 'selectedForTonight' status/ingredients matched)
            val matchedNames = recipe.presentIngredients.map { it.lowercase().trim() }.toSet()
            val activeList = ingredients.value
            
            // Delete ingredients that match this recipe from the database (they were eaten!)
            activeList.forEach { ing ->
                if (matchedNames.contains(ing.name.lowercase().trim()) || ing.selectedForTonight) {
                    repository.deleteIngredient(ing)
                }
            }

            // 2. Add stats updates
            val savedCount = recipe.presentIngredients.size.coerceAtLeast(1)
            repository.incrementStat("items_saved", savedCount.toDouble())
            repository.incrementStat("waste_prevented_kg", savedCount * 0.6) // estimate 0.6kg per item
            repository.incrementStat("money_saved_usd", savedCount * 3.0)   // estimate $3 saved per item

            val cookedMeals = stats.value["meals_cooked"] ?: 0.0
            repository.setStat("meals_cooked", cookedMeals + 1.0)

            // Increment streak
            val streak = stats.value["streak_days"] ?: 0.0
            repository.setStat("streak_days", streak + 1.0)

            // 3. Evaluate Achievements dynamically
            val totalSaved = (stats.value["items_saved"] ?: 0.0) + savedCount
            val totalMoney = (stats.value["money_saved_usd"] ?: 0.0) + (savedCount * 3.0)
            val totalMeals = cookedMeals + 1.0

            if (totalSaved >= 10.0) {
                repository.unlockAchievement(
                    id = "zero_waste_hero",
                    title = "Zero Waste Hero",
                    description = "Rescued more than 10 ingredients from being dumped!",
                    iconName = "ic_stars"
                )
            }
            if (totalMoney >= 50.0) {
                repository.unlockAchievement(
                    id = "fridge_master",
                    title = "Fridge Master",
                    description = "Saved over $50 from expiring fridge food!",
                    iconName = "ic_payments"
                )
            }
            if (totalMeals >= 3.0) {
                repository.unlockAchievement(
                    id = "meal_wizard",
                    title = "Meal Wizard",
                    description = "Cooked 3 or more delicious zero-waste recipes!",
                    iconName = "ic_restaurant"
                )
            }

            // 4. Return to home screen
            _selectedRecipe.value = null
            navigateTo(Screen.Landing)
        }
    }
}
