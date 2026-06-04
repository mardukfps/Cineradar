package com.example.data.api

import android.util.Log
import com.example.BuildConfig
import com.example.data.local.DoramaEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GeminiRecommendationService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun getPersonalizedRecommendations(
        history: List<DoramaEntity>,
        favorites: List<DoramaEntity>,
        allAvailable: List<DoramaEntity>
    ): List<DoramaEntity> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        val hasApiKey = apiKey.isNotEmpty() && apiKey != "MY_GEMINI_API_KEY"

        if (!hasApiKey || history.isEmpty()) {
            return@withContext getRuleBasedRecommendations(history, favorites, allAvailable)
        }

        try {
            // Build a clear contextual prompt in Portuguese for Gemini
            val historyText = history.joinToString("\n") { 
                "- ${it.title} (${it.category}, Nota dada: ${it.userRating ?: "Sem nota"}, Recomendação: ${it.userRecommendation ?: "Não informado"})" 
            }
            val favoritesText = favorites.joinToString("\n") { "- ${it.title} (Gêneros: ${it.genreIds})" }
            val candidatesText = allAvailable.filter { d -> !history.any { h -> h.id == d.id } }.joinToString("\n") { 
                "- ID: ${it.id} | Título: ${it.title} | Gêneros: ${it.genreIds} | Sinopse: ${it.overview}" 
            }

            if (candidatesText.isEmpty()) {
                return@withContext getRuleBasedRecommendations(history, favorites, allAvailable)
            }

            val prompt = """
                Você é um especialista em dramas asiáticos (Doramas) parceiro do Dorama Tracker.
                O usuário assistiu os seguintes doramas:
                $historyText
                
                Seus doramas favoritos são:
                $favoritesText
                
                Selecione até 3 doramas do catálogo abaixo que sejam mais relevantes para este usuário. Retorne APENAS uma lista simples dos IDs recomendados separados por vírgula. Nenhum outro texto, explicação ou pontuação.
                Exemplo de saída: cloy_1001, vinc_1002
                
                Catálogo disponível para recomendação:
                $candidatesText
            """.trimIndent()

            val jsonRequest = JSONObject()
            val contents = JSONArray()
            val contentItem = JSONObject()
            val parts = JSONArray()
            val partItem = JSONObject()
            partItem.put("text", prompt)
            parts.put(partItem)
            contentItem.put("parts", parts)
            contents.put(contentItem)
            jsonRequest.put("contents", contents)

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val requestBody = jsonRequest.toString().toRequestBody(mediaType)

            val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"
            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val responseBody = response.body?.string()
                if (!responseBody.isNullOrBlank()) {
                    val root = JSONObject(responseBody)
                    val candidates = root.optJSONArray("candidates")
                    if (candidates != null && candidates.length() > 0) {
                        val text = candidates.getJSONObject(0)
                            .getJSONObject("content")
                            .getJSONArray("parts")
                            .getJSONObject(0)
                            .optString("text")
                        
                        val recommendedIds = text.split(",")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                        
                        val filteredRecommendations = allAvailable.filter { recommendedIds.contains(it.id) }
                        if (filteredRecommendations.isNotEmpty()) {
                            return@withContext filteredRecommendations
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("GEMINI_SERVICE", "Error calling Gemini for recommendations, falling back", e)
        }

        return@withContext getRuleBasedRecommendations(history, favorites, allAvailable)
    }

    private fun getRuleBasedRecommendations(
        history: List<DoramaEntity>,
        favorites: List<DoramaEntity>,
        allAvailable: List<DoramaEntity>
    ): List<DoramaEntity> {
        // Find dramas the user hasn't watched yet
        val unwatched = allAvailable.filter { d -> !history.any { h -> h.id == d.id } }
        if (unwatched.isEmpty()) {
            return allAvailable.take(3)
        }

        // Extract user's favorite genres based on favorites list or high ratings
        val favoriteGenres = (favorites + history.filter { (it.userRating ?: 0f) >= 7f })
            .flatMap { it.genreIds.split(",") }
            .map { it.trim() }
            .groupBy { it }
            .mapValues { it.value.size }
            .entries
            .sortedByDescending { it.value }
            .map { it.key }

        if (favoriteGenres.isEmpty()) {
            // General fallback: sort by rating
            return unwatched.sortedByDescending { it.rating }.take(3)
        }

        // Score unwatched doramas based on matching favorite genres
        val scored = unwatched.map { dorama ->
            val genres = dorama.genreIds.split(",").map { it.trim() }
            var score = 0
            for ((index, favGenre) in favoriteGenres.withIndex()) {
                if (genres.contains(favGenre)) {
                    // Match primary genres higher
                    score += (10 - index).coerceAtLeast(1)
                }
            }
            dorama to score
        }

        return scored.sortedByDescending { it.second }
            .map { it.first }
            .take(3)
    }
}
