package com.example.data.repository

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.data.api.*
import com.example.data.local.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

class FridgeRepository(private val dao: IngredientDao) {

    val allIngredientsFlow: Flow<List<IngredientEntity>> = dao.getAllIngredientsFlow()
    val allStatsFlow: Flow<List<FoodWasteStatEntity>> = dao.getAllStatsFlow()
    val allAchievementsFlow: Flow<List<UnlockedAchievementEntity>> = dao.getAllAchievementsFlow()

    suspend fun insertIngredient(ingredient: IngredientEntity) = withContext(Dispatchers.IO) {
        dao.insertIngredient(ingredient)
    }

    suspend fun insertIngredients(ingredients: List<IngredientEntity>) = withContext(Dispatchers.IO) {
        dao.insertIngredients(ingredients)
    }

    suspend fun updateIngredient(ingredient: IngredientEntity) = withContext(Dispatchers.IO) {
        dao.updateIngredient(ingredient)
    }

    suspend fun deleteIngredient(ingredient: IngredientEntity) = withContext(Dispatchers.IO) {
        dao.deleteIngredient(ingredient)
    }

    suspend fun deleteIngredientById(id: Int) = withContext(Dispatchers.IO) {
        dao.deleteIngredientById(id)
    }

    suspend fun clearAllIngredients() = withContext(Dispatchers.IO) {
        dao.clearAllIngredients()
    }

    suspend fun incrementStat(key: String, delta: Double) = withContext(Dispatchers.IO) {
        val current = dao.getStat(key)?.statValue ?: 0.0
        dao.insertStat(FoodWasteStatEntity(key, current + delta))
    }

    suspend fun setStat(key: String, value: Double) = withContext(Dispatchers.IO) {
        dao.insertStat(FoodWasteStatEntity(key, value))
    }

    suspend fun unlockAchievement(id: String, title: String, description: String, iconName: String) = withContext(Dispatchers.IO) {
        dao.insertAchievement(
            UnlockedAchievementEntity(
                achievementId = id,
                title = title,
                description = description,
                iconName = iconName
            )
        )
    }

    // Convert Bitmap to Base64 String for Gemini vision requests
    private fun Bitmap.toBase64(): String {
        val outputStream = ByteArrayOutputStream()
        this.compress(Bitmap.CompressFormat.JPEG, 70, outputStream)
        val byteArray = outputStream.toByteArray()
        return Base64.encodeToString(byteArray, Base64.NO_WRAP)
    }

    /**
     * Parse camera/uploaded image using Gemini Vision endpoint
     */
    suspend fun scanIngredientsFromImage(bitmap: Bitmap): List<IngredientEntity> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w("FridgeRepository", "Gemini API key is not configured. Falling back to Mock Simulation.")
            return@withContext getMockScanResults()
        }

        val prompt = """
            Analyze this photo of a refrigerator interior. Identify all visible food items and ingredients.
            Return a JSON object with a single list key "ingredients" containing detected food items.
            Each detected food item must have a name, a category (strictly one of: "veg", "fruit", "dairy", "meat", "condiment", "drink", "leftover"), a confidence percentage (1-100), and freshnessDays (estimated number of days before spoiling - usually 2-20 days).
            Be inclusive and detail-oriented.
            
            Format of the JSON output:
            {
              "ingredients": [
                {
                  "name": "Eggs",
                  "category": "dairy",
                  "confidence": 95,
                  "freshnessDays": 14
                }
              ]
            }
        """.trimIndent()

        val base64Image = bitmap.toBase64()
        val request = GenerateContentRequest(
            contents = listOf(
                Content(
                    parts = listOf(
                        Part(text = prompt),
                        Part(inlineData = InlineData(mimeType = "image/jpeg", data = base64Image))
                    )
                )
            ),
            generationConfig = GenerationConfig(responseMimeType = "application/json", temperature = 0.2f)
        )

        try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (jsonText != null) {
                val adapter = RetrofitClient.moshiInstance.adapter(DetectedIngredientsResponse::class.java)
                val detected = adapter.fromJson(jsonText)
                if (detected != null) {
                    val now = System.currentTimeMillis()
                    return@withContext detected.ingredients.map {
                        IngredientEntity(
                            name = it.name.capitalize(),
                            category = it.category.lowercase(),
                            purchaseDate = now,
                            estimatedExpirationDays = it.freshnessDays,
                            confidence = it.confidence
                        )
                    }
                }
            }
            throw Exception("Failed to extract ingredients json from Gemini API")
        } catch (e: Exception) {
            Log.e("FridgeRepository", "Gemini API scan error: ${e.message}. Falling back to Simulation.", e)
            return@withContext getMockScanResults()
        }
    }

    /**
     * Recipe generation based on user mode and ingredients list
     */
    suspend fun generateRecipes(
        localIngredients: List<IngredientEntity>,
        userMode: String, // "Classic", "Leftover Rescue", "Lazy", "Student", "Gym"
        customQuery: String = ""
    ): List<RecipeMatch> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY" || localIngredients.isEmpty() && customQuery.isEmpty()) {
            return@withContext getMockRecipes(localIngredients, userMode, customQuery)
        }

        val ingredientsString = localIngredients.joinToString(separator = "\n") {
            val daysLeft = ((it.purchaseDate + (it.estimatedExpirationDays * 24 * 3600 * 1000L)) - System.currentTimeMillis()) / (24 * 3600 * 1000L)
            "- ${it.name} (${it.category}), purchased ${it.estimatedExpirationDays - daysLeft} days ago, estimated expiring in $daysLeft days"
        }

        val prompt = """
            You are a master zero-waste chef. Suggest 3 recipes based on these ingredients in the user's fridge:
            $ingredientsString
            
            Manual additions or search notes: $customQuery
            
            User's selected diet/cooking mode: $userMode
            
            Instructions:
            1. Suggest exactly 3 matching recipes.
            2. Match Score Formula:
               Recipe Score = 40% ingredient match (using what is currently in fridge), 25% age (prioritize ingredients with few days left before expiration), 20% cooking simplicity (under 5 steps), 10% prep time (under 15 min), 5% mode relevance.
            3. Respect User Mode:
               - "Leftover Rescue": Strongly force recipes that consume near-expiry or oldest components first, especially leftovers or greens.
               - "Lazy": Force recipes with under 15 minutes of preparation, under 5 steps, with minimal dishes/complexity.
               - "Student": Focus on extremely cheap, high-protein/dense budget meals.
               - "Gym": Focus on high-protein, clean, low-calorie, healthy macros.
               - "Classic": Standard overall balances.
            
            Return exactly a JSON object having the key "recipes" which holds a list. Do not surround with anything else.
            
            JSON schema:
            {
              "recipes": [
                {
                  "name": "Omelette with Cheese",
                  "matchScore": 95,
                  "presentIngredients": ["Eggs", "Cheese"],
                  "missingIngredients": ["Butter"],
                  "optionalIngredients": ["Tomato"],
                  "timeMin": 10,
                  "difficulty": "Easy",
                  "calories": 280,
                  "steps": [
                    "Crack and beat eggs in a small bowl.",
                    "Heat a pan and add eggs.",
                    "Fold in cheese before fully cooked and serve."
                  ],
                  "whyThisRecipe": "This recipe perfectly rescues your Milk and Eggs, consuming them 1 day before they expire!"
                }
              ]
            }
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(responseMimeType = "application/json", temperature = 0.4f)
        )

        try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (jsonText != null) {
                val adapter = RetrofitClient.moshiInstance.adapter(RecipeMatchesResponse::class.java)
                val matches = adapter.fromJson(jsonText)
                if (matches != null) {
                    return@withContext matches.recipes
                }
            }
            throw Exception("Failed to extract recipes JSON from Gemini responses")
        } catch (e: Exception) {
            Log.e("FridgeRepository", "Gemini API recipe error: ${e.message}. Falling back to simulation.", e)
            return@withContext getMockRecipes(localIngredients, userMode, customQuery)
        }
    }

    // Standard simulation in case of API failure or offline mode.
    private fun getMockScanResults(): List<IngredientEntity> {
        val now = System.currentTimeMillis()
        return listOf(
            IngredientEntity(name = "Eggs", category = "dairy", purchaseDate = now, estimatedExpirationDays = 14, confidence = 98),
            IngredientEntity(name = "Tomato", category = "veg", purchaseDate = now, estimatedExpirationDays = 6, confidence = 95),
            IngredientEntity(name = "Cheese", category = "dairy", purchaseDate = now, estimatedExpirationDays = 12, confidence = 89),
            IngredientEntity(name = "Milk", category = "dairy", purchaseDate = now, estimatedExpirationDays = 4, confidence = 74), // low confidence -> triggers confirmation ask
            IngredientEntity(name = "Onion", category = "veg", purchaseDate = now, estimatedExpirationDays = 10, confidence = 92),
            IngredientEntity(name = "Spinach", category = "veg", purchaseDate = now, estimatedExpirationDays = 3, confidence = 82)
        )
    }

    private fun getMockRecipes(
        ingredients: List<IngredientEntity>,
        userMode: String,
        customQuery: String
    ): List<RecipeMatch> {
        val names = ingredients.map { it.name.lowercase() }.toSet()
        val hasTomato = names.contains("tomato")
        val hasEggs = names.contains("eggs")
        val hasSpinach = names.contains("spinach")
        val hasCheese = names.contains("cheese")
        val hasMilk = names.contains("milk")

        val list = mutableListOf<RecipeMatch>()

        if (userMode == "Lazy" || userMode == "Leftover Rescue" || (hasEggs && hasTomato)) {
            list.add(
                RecipeMatch(
                    name = "Quick Tomato Omelette",
                    matchScore = 96,
                    presentIngredients = listOfNotNull(
                        if (hasEggs) "Eggs" else null,
                        if (hasTomato) "Tomato" else null,
                        if (names.contains("onion")) "Onion" else null
                    ),
                    missingIngredients = listOf("Pepper"),
                    optionalIngredients = listOf("Cheese"),
                    timeMin = 10,
                    difficulty = "Easy",
                    calories = 250,
                    steps = listOf(
                        "Dice tomato and onion finely.",
                        "Beat 2 eggs in a bowl with a splash of milk.",
                        "Mix vegetables into the eggs.",
                        "Cook in a hot pan for 5 minutes until fluffy.",
                        "Serve hot!"
                    ),
                    whyThisRecipe = "Consumes perishable tomato and eggs expiring soon. Uses minimal dishes!"
                )
            )
        }

        if (userMode == "Gym" || hasEggs || hasSpinach) {
            list.add(
                RecipeMatch(
                    name = "Green Protein Scramble",
                    matchScore = 92,
                    presentIngredients = listOfNotNull(
                        if (hasEggs) "Eggs" else null,
                        if (hasSpinach) "Spinach" else null,
                        if (hasCheese) "Cheese" else null
                    ),
                    missingIngredients = emptyList(),
                    optionalIngredients = listOf("Mushrooms"),
                    timeMin = 12,
                    difficulty = "Easy",
                    calories = 310,
                    steps = listOf(
                        "Wash spinach leaves and press them dry.",
                        "Sauté spinach in a pan with a drop of oil for 1 minute.",
                        "Whisk eggs with a fork and pour into the pan.",
                        "Stir continuously until cooked, sprinkling cheese in the final 30 seconds."
                    ),
                    whyThisRecipe = "Packed with high-protein eggs and iron-rich spinach which will spoil in 2 days."
                )
            )
        }

        if (userMode == "Student" || hasCheese || hasTomato || customQuery.contains("bread")) {
            list.add(
                RecipeMatch(
                    name = "Melted Cheese & Tomato Toast",
                    matchScore = 88,
                    presentIngredients = listOfNotNull(
                        if (hasCheese) "Cheese" else null,
                        if (hasTomato) "Tomato" else null
                    ),
                    missingIngredients = listOf("Bread"),
                    optionalIngredients = listOf("Oregano", "Butter"),
                    timeMin = 8,
                    difficulty = "Easy",
                    calories = 340,
                    steps = listOf(
                        "Toast bread slice lightly.",
                        "Place thin tomato slices followed by generous cheese layer on top.",
                        "Broil or pan-toast with lid on for 3 minutes until cheese is golden and bubbling.",
                        "Sprinkle with dry herbs if possible."
                    ),
                    whyThisRecipe = "Budget-friendly comfort food rescuing cheese from expiration."
                )
            )
        }

        if (list.isEmpty()) {
            list.add(
                RecipeMatch(
                    name = "Fresh Garden Pasta Salad",
                    matchScore = 80,
                    presentIngredients = ingredients.map { it.name }.take(2),
                    missingIngredients = listOf("Pasta", "Olive Oil"),
                    timeMin = 15,
                    difficulty = "Easy",
                    calories = 420,
                    steps = listOf(
                        "Boil pasta in salted water for 10 minutes then drain.",
                        "Dice any greens and vegetables you have.",
                        "Toss all together with olive oil and a dash of vinegar."
                    ),
                    whyThisRecipe = "Flexible fridge-clearing recipe for random veggies."
                )
            )
        }

        return list.take(3)
    }

    private fun String.capitalize(): String {
        return this.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }
}
