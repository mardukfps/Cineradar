package com.example.data.api

import android.util.Log
import com.example.data.local.DoramaEntity
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DoramaApiClient(private val tmdbApiKey: String) {

    private val client = OkHttpClient()
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

    // Query TMDB API dynamically if key is supplied
    suspend fun searchTmdb(query: String): List<DoramaEntity> = withContext(Dispatchers.IO) {
        if (tmdbApiKey.isBlank() || tmdbApiKey == "YOUR_TMDB_API_KEY") {
            Log.d("TMDB_CLIENT", "API key not config or blank. Fallback to local.")
            return@withContext emptyList()
        }

        try {
            val url = "https://api.themoviedb.org/3/search/tv?api_key=$tmdbApiKey&query=${java.net.URLEncoder.encode(query, "UTF-8")}&language=pt-BR"
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()
            
            if (!response.isSuccessful) return@withContext emptyList()
            
            val jsonBody = response.body?.string() ?: return@withContext emptyList()
            val jsonObject = JSONObject(jsonBody)
            val results = jsonObject.optJSONArray("results") ?: return@withContext emptyList()
            
            val list = mutableListOf<DoramaEntity>()
            for (i in 0 until Math.min(results.length(), 8)) {
                val item = results.getJSONObject(i)
                val id = "tmdb_" + item.optString("id")
                val title = item.optString("name", item.optString("original_name", ""))
                val originalTitle = item.optString("original_name", "")
                val overview = item.optString("overview", "Sem descrição disponível.")
                val posterPathRelative = item.optString("poster_path", "")
                val posterPath = if (posterPathRelative.isNotEmpty() && posterPathRelative != "null") {
                    "https://image.tmdb.org/t/p/w500$posterPathRelative"
                } else null
                
                val backdropPathRelative = item.optString("backdrop_path", "")
                val backdropPath = if (backdropPathRelative.isNotEmpty() && backdropPathRelative != "null") {
                    "https://image.tmdb.org/t/p/w1280$backdropPathRelative"
                } else null
                
                val rating = item.optDouble("vote_average", 0.0)
                val releaseDate = item.optString("first_air_date", "Desconhecido")
                
                // Fetch genre ids & map or default
                val genreIdsList = mutableListOf<String>()
                val genreArray = item.optJSONArray("genre_ids")
                if (genreArray != null) {
                    for (g in 0 until genreArray.length()) {
                        val genreId = genreArray.getInt(g)
                        val name = getGenreNameById(genreId)
                        if (name.isNotEmpty()) genreIdsList.add(name)
                    }
                }
                
                val genreIds = if (genreIdsList.isEmpty()) "Drama" else genreIdsList.joinToString(",")
                
                list.add(
                    DoramaEntity(
                        id = id,
                        title = title,
                        originalTitle = originalTitle,
                        overview = overview,
                        posterPath = posterPath,
                        backdropPath = backdropPath,
                        rating = rating,
                        releaseDate = releaseDate,
                        genreIds = genreIds,
                        category = "K-Drama", // Default category, can map later
                        episodesCount = 16, // Default guess
                        status = "Completed"
                    )
                )
            }
            return@withContext list
        } catch (e: Exception) {
            Log.e("TMDB_CLIENT", "Error fetching from TMDb", e)
            return@withContext emptyList()
        }
    }

    private fun getGenreNameById(id: Int): String {
        return when (id) {
            18 -> "Drama"
            35 -> "Comedy"
            10749 -> "Romance"
            10759 -> "Action"
            10765 -> "Sci-Fi"
            9648 -> "Mystery"
            10768 -> "War"
            80 -> "Crime"
            else -> ""
        }
    }
}
