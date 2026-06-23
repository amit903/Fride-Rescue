package com.example.data.api

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    @Json(name = "contents") val contents: List<Content>,
    @Json(name = "generationConfig") val generationConfig: GenerationConfig? = null,
    @Json(name = "systemInstruction") val systemInstruction: Content? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    @Json(name = "parts") val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class Part(
    @Json(name = "text") val text: String? = null,
    @Json(name = "inlineData") val inlineData: InlineData? = null
)

@JsonClass(generateAdapter = true)
data class InlineData(
    @Json(name = "mimeType") val mimeType: String,
    @Json(name = "data") val data: String
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    @Json(name = "responseMimeType") val responseMimeType: String? = "application/json",
    @Json(name = "temperature") val temperature: Float? = 0.2f
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    @Json(name = "candidates") val candidates: List<Candidate>?
)

@JsonClass(generateAdapter = true)
data class Candidate(
    @Json(name = "content") val content: Content?
)

// --- Domain Models mapped from JSON texts returned by Gemini ---

@JsonClass(generateAdapter = true)
data class DetectedIngredient(
    @Json(name = "name") val name: String,
    @Json(name = "category") val category: String, // "veg", "fruit", "dairy", "meat", "condiment", "drink", "leftover"
    @Json(name = "confidence") val confidence: Int,
    @Json(name = "freshnessDays") val freshnessDays: Int // Estimate days it will last
)

@JsonClass(generateAdapter = true)
data class DetectedIngredientsResponse(
    @Json(name = "ingredients") val ingredients: List<DetectedIngredient>
)

@JsonClass(generateAdapter = true)
data class RecipeMatch(
    @Json(name = "name") val name: String,
    @Json(name = "matchScore") val matchScore: Int,
    @Json(name = "presentIngredients") val presentIngredients: List<String>,
    @Json(name = "missingIngredients") val missingIngredients: List<String>,
    @Json(name = "optionalIngredients") val optionalIngredients: List<String> = emptyList(),
    @Json(name = "timeMin") val timeMin: Int,
    @Json(name = "difficulty") val difficulty: String,
    @Json(name = "calories") val calories: Int,
    @Json(name = "steps") val steps: List<String>,
    @Json(name = "whyThisRecipe") val whyThisRecipe: String
)

@JsonClass(generateAdapter = true)
data class RecipeMatchesResponse(
    @Json(name = "recipes") val recipes: List<RecipeMatch>
)
