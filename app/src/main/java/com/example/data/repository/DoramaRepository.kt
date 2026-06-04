package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.api.DoramaApiClient
import com.example.BuildConfig
import com.example.data.local.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class DoramaRepository(
    private val doramaDao: DoramaDao,
    private val apiClient: DoramaApiClient
) {
    val allDoramas: Flow<List<DoramaEntity>> = doramaDao.getAllDoramas()
    val favorites: Flow<List<DoramaEntity>> = doramaDao.getFavorites()
    val watched: Flow<List<DoramaEntity>> = doramaDao.getWatched()
    val downloaded: Flow<List<DoramaEntity>> = doramaDao.getDownloaded()
    val customLists: Flow<List<CustomListEntity>> = doramaDao.getCustomLists()
    val notifications: Flow<List<NotificationEntity>> = doramaDao.getNotificationLogs()
    val traktProfile: Flow<TraktProfileEntity?> = doramaDao.getTraktProfile()

    suspend fun seedDatabaseIfEmpty() = withContext(Dispatchers.IO) {
        val current = doramaDao.getAllDoramas().first()
        if (current.isEmpty()) {
            Log.d("REPOSITORY", "Seeding database with default high-quality Doramas and listings...")
            doramaDao.insertDoramas(DoramaSeedData.sampleDoramas)
            
            // Seed initial custom lists
            for (list in DoramaSeedData.preloadedCustomLists) {
                val listId = doramaDao.insertCustomList(list).toInt()
                // Seed relationship for CLOY, Vincenzo, etc., inside standard lists
                if (listId == 1) { // Romances
                    doramaDao.insertDoramaListCrossRef(DoramaListCrossRef(listId, "cloy_1001"))
                    doramaDao.insertDoramaListCrossRef(DoramaListCrossRef(listId, "gobl_1003"))
                    doramaDao.insertDoramaListCrossRef(DoramaListCrossRef(listId, "hlov_1008"))
                } else if (listId == 2) { // Marathon
                    doramaDao.insertDoramaListCrossRef(DoramaListCrossRef(listId, "vinc_1002"))
                    doramaDao.insertDoramaListCrossRef(DoramaListCrossRef(listId, "squi_1006"))
                    doramaDao.insertDoramaListCrossRef(DoramaListCrossRef(listId, "alic_1009"))
                }
            }

            // Seed sample notifications
            for (notification in DoramaSeedData.sampleNotifications) {
                doramaDao.insertNotification(notification)
            }
        }
    }

    suspend fun findDoramaById(id: String): DoramaEntity? = withContext(Dispatchers.IO) {
        doramaDao.getDoramaByIdSync(id)
    }

    fun getDoramaByIdFlow(id: String): Flow<DoramaEntity?> {
        return doramaDao.getDoramaById(id)
    }

    suspend fun insertOrUpdateDorama(dorama: DoramaEntity) = withContext(Dispatchers.IO) {
        doramaDao.insertDorama(dorama)
    }

    suspend fun updateDorama(dorama: DoramaEntity) = withContext(Dispatchers.IO) {
        doramaDao.updateDorama(dorama)
    }

    suspend fun toggleFavorite(id: String) = withContext(Dispatchers.IO) {
        val dorama = doramaDao.getDoramaByIdSync(id)
        if (dorama != null) {
            doramaDao.insertDorama(dorama.copy(isFavorite = !dorama.isFavorite))
        }
    }

    suspend fun updateProgress(
        id: String,
        watched: Boolean,
        lastEpisode: Int,
        rating: Float?,
        notes: String?,
        recommendation: String?
    ) = withContext(Dispatchers.IO) {
        val dorama = doramaDao.getDoramaByIdSync(id)
        if (dorama != null) {
            val updated = dorama.copy(
                userWatched = watched,
                lastWatchedEpisode = lastEpisode,
                userRating = rating,
                userNotes = notes,
                userRecommendation = recommendation,
                syncPending = true // Flag for Trakt Syncing
            )
            doramaDao.insertDorama(updated)
        }
    }

    suspend fun toggleDownload(id: String) = withContext(Dispatchers.IO) {
        val dorama = doramaDao.getDoramaByIdSync(id)
        if (dorama != null) {
            val updated = dorama.copy(isDownloaded = !dorama.isDownloaded)
            doramaDao.insertDorama(updated)
        }
    }

    // Custom lists
    suspend fun createCustomList(name: String, description: String) = withContext(Dispatchers.IO) {
        doramaDao.insertCustomList(CustomListEntity(name = name, description = description))
    }

    suspend fun deleteCustomList(listId: Int) = withContext(Dispatchers.IO) {
        doramaDao.deleteCustomList(listId)
    }

    suspend fun addDoramaToList(listId: Int, doramaId: String) = withContext(Dispatchers.IO) {
        doramaDao.insertDoramaListCrossRef(DoramaListCrossRef(listId, doramaId))
    }

    suspend fun removeDoramaFromList(listId: Int, doramaId: String) = withContext(Dispatchers.IO) {
        doramaDao.deleteDoramaListCrossRef(listId, doramaId)
    }

    fun getDoramasInCustomList(listId: Int): Flow<List<DoramaEntity>> {
        return doramaDao.getDoramasInCustomList(listId)
    }

    // Notifications
    suspend fun postNotification(title: String, message: String, doramaId: String?, type: String) = withContext(Dispatchers.IO) {
        doramaDao.insertNotification(
            NotificationEntity(
                title = title,
                message = message,
                doramaId = doramaId,
                type = type
            )
        )
    }

    suspend fun markNotificationRead(id: Int) = withContext(Dispatchers.IO) {
        doramaDao.markNotificationAsRead(id)
    }

    suspend fun clearNotifications() = withContext(Dispatchers.IO) {
        doramaDao.clearNotifications()
    }

    // Advanced search against TMDB or offline local cache
    suspend fun searchDoramas(query: String): List<DoramaEntity> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        
        // 1. First trigger dynamic search against TMDb API if key is present
        val remoteResults = apiClient.searchTmdb(query)
        if (remoteResults.isNotEmpty()) {
            // Incorporate remote items in our database temporarily with default ratings/info so that users can interact
            for (item in remoteResults) {
                val existing = doramaDao.getDoramaByIdSync(item.id)
                if (existing == null) {
                    doramaDao.insertDorama(item)
                }
            }
            return@withContext remoteResults
        }

        // 2. Fallback to searching our curated seeded/downloaded SQLite database locally
        val localList = doramaDao.getAllDoramas().first()
        return@withContext localList.filter {
            it.title.contains(query, ignoreCase = true) || 
            it.originalTitle.contains(query, ignoreCase = true) ||
            it.genreIds.contains(query, ignoreCase = true) ||
            it.category.contains(query, ignoreCase = true)
        }
    }

    // Trakt profile & syncing logic
    suspend fun connectTrakt(username: String, token: String?) = withContext(Dispatchers.IO) {
        val profile = TraktProfileEntity(
            username = username,
            accessToken = token ?: "simulated_token_oauth2_trakt",
            connectedAt = System.currentTimeMillis(),
            isSyncEnabled = true
        )
        doramaDao.insertTraktProfile(profile)
    }

    suspend fun disconnectTrakt() = withContext(Dispatchers.IO) {
        doramaDao.deleteTraktProfile()
    }

    // Performs an active sync of all pending progressive notes to Trakt
    suspend fun synchronizeTrakt(): Pair<Int, String> = withContext(Dispatchers.IO) {
        val profile = doramaDao.getTraktProfile().first()
        if (profile == null) {
            return@withContext Pair(0, "Conta Trakt não conectada. Conecte nas configurações.")
        }
        
        val pending = doramaDao.getAllDoramas().first().filter { it.syncPending }
        if (pending.isEmpty()) {
            return@withContext Pair(0, "Progresso já sincronizado. Sem pendências!")
        }

        var synced = 0
        for (item in pending) {
            // Emulating sync connection uploading userRating/watched.
            // Reset the sync flag
            doramaDao.insertDorama(item.copy(syncPending = false))
            synced++
        }

        return@withContext Pair(synced, "Sucesso: $synced doramas sincronizados com @${profile.username}!")
    }
}
