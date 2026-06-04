package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.DoramaApiClient
import com.example.data.api.GeminiRecommendationService
import com.example.data.local.*
import com.example.data.repository.DoramaRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class DoramaViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val doramaDao = database.doramaDao()
    
    // Read key from BuildConfig. If empty/default, it will default to empty mode
    private val tmdbApiKey = com.example.BuildConfig.TMDB_API_KEY
    private val apiClient = DoramaApiClient(tmdbApiKey)
    private val geminiService = GeminiRecommendationService()

    private val repository = DoramaRepository(doramaDao, apiClient)

    // UI States
    val allDoramas: StateFlow<List<DoramaEntity>> = repository.allDoramas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<DoramaEntity>> = repository.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val watched: StateFlow<List<DoramaEntity>> = repository.watched
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloaded: StateFlow<List<DoramaEntity>> = repository.downloaded
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customLists: StateFlow<List<CustomListEntity>> = repository.customLists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationEntity>> = repository.notifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val traktProfile: StateFlow<TraktProfileEntity?> = repository.traktProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Filter states
    private val _selectedCategory = MutableStateFlow("Todos")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedGenre = MutableStateFlow("Todos")
    val selectedGenre: StateFlow<String> = _selectedGenre.asStateFlow()

    // Search state
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResult = MutableStateFlow<List<DoramaEntity>>(emptyList())
    val searchResult: StateFlow<List<DoramaEntity>> = _searchResult.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    // Offline mode toggle
    private val _isOfflineMode = MutableStateFlow(false)
    val isOfflineMode: StateFlow<Boolean> = _isOfflineMode.asStateFlow()

    // Personalized AI recommendations
    private val _recommendations = MutableStateFlow<List<DoramaEntity>>(emptyList())
    val recommendations: StateFlow<List<DoramaEntity>> = _recommendations.asStateFlow()

    // Active detail item
    private val _selectedDoramaId = MutableStateFlow<String?>(null)
    val selectedDorama: StateFlow<DoramaEntity?> = _selectedDoramaId
        .flatMapLatest { id ->
            if (id == null) flowOf(null) else repository.getDoramaByIdFlow(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Trakt Sync messages
    private val _syncStatus = MutableStateFlow<String?>(null)
    val syncStatus: StateFlow<String?> = _syncStatus.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    // Custom List Selection
    private val _activeCustomListId = MutableStateFlow<Int?>(null)
    val activeCustomList: StateFlow<CustomListEntity?> = _activeCustomListId
        .map { id ->
            if (id == null) null else customLists.value.find { it.id == id }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeCustomListDoramas: StateFlow<List<DoramaEntity>> = _activeCustomListId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.getDoramasInCustomList(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            // Seed the database if it is empty (First run or fresh install)
            repository.seedDatabaseIfEmpty()
            
            // Generate initial recommendations
            refreshRecommendations()
        }

        // Auto-refresh recommendations whenever history changes
        viewModelScope.launch {
            combine(watched, favorites) { _, _ -> }.distinctUntilChanged().collect {
                refreshRecommendations()
            }
        }
    }

    fun setCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setGenre(genre: String) {
        _selectedGenre.value = genre
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            _searchResult.value = emptyList()
            return
        }
        performSearch(query)
    }

    private fun performSearch(query: String) {
        viewModelScope.launch {
            _isSearching.value = true
            // If offline, repository checks only cached items, otherwise queries TMDB
            val results = if (_isOfflineMode.value) {
                val list = allDoramas.value
                list.filter {
                    it.title.contains(query, ignoreCase = true) || 
                    it.originalTitle.contains(query, ignoreCase = true)
                }
            } else {
                repository.searchDoramas(query)
            }
            _searchResult.value = results
            _isSearching.value = false
        }
    }

    fun toggleOfflineMode() {
        _isOfflineMode.value = !_isOfflineMode.value
        // If offline mode is enabled, cancel any on-going dynamic API search
        if (_isOfflineMode.value) {
            _searchResult.value = emptyList()
            _searchQuery.value = ""
        }
    }

    fun selectDorama(id: String?) {
        _selectedDoramaId.value = id
    }

    fun selectCustomList(id: Int?) {
        _activeCustomListId.value = id
    }

    // Database manipulation
    fun toggleFavorite(id: String) {
        viewModelScope.launch {
            repository.toggleFavorite(id)
        }
    }

    fun toggleDownload(id: String) {
        viewModelScope.launch {
            repository.toggleDownload(id)
            val d = repository.findDoramaById(id)
            if (d != null && d.isDownloaded) {
                // Post a friendly notification
                repository.postNotification(
                    title = "Download Concluído!",
                    message = "Todos os episódios de '${d.title}' foram baixados e estão prontos para assistir offline.",
                    doramaId = d.id,
                    type = "NEW_EPISODE"
                )
            }
        }
    }

    fun updateProgress(
        id: String,
        watched: Boolean,
        lastEpisode: Int,
        rating: Float?,
        notes: String?,
        recommendation: String?
    ) {
        viewModelScope.launch {
            repository.updateProgress(id, watched, lastEpisode, rating, notes, recommendation)
        }
    }

    fun createList(name: String, description: String) {
        viewModelScope.launch {
            repository.createCustomList(name, description)
        }
    }

    fun deleteList(id: Int) {
        viewModelScope.launch {
            if (_activeCustomListId.value == id) _activeCustomListId.value = null
            repository.deleteCustomList(id)
        }
    }

    fun addDoramaToActiveList(doramaId: String) {
        val listId = _activeCustomListId.value ?: return
        viewModelScope.launch {
            repository.addDoramaToList(listId, doramaId)
        }
    }

    fun removeDoramaFromActiveList(doramaId: String) {
        val listId = _activeCustomListId.value ?: return
        viewModelScope.launch {
            repository.removeDoramaFromList(listId, doramaId)
        }
    }

    // Notification commands
    fun readNotification(id: Int) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    fun clearAllNotifications() {
        viewModelScope.launch {
            repository.clearNotifications()
        }
    }

    // Trakt Sync commands
    fun connectTrakt(username: String) {
        viewModelScope.launch {
            repository.connectTrakt(username, null)
            _syncStatus.value = "Conta @$username vinculada ao Trakt!"
        }
    }

    fun disconnectTrakt() {
        viewModelScope.launch {
            repository.disconnectTrakt()
            _syncStatus.value = "Conta Trakt desconectada com sucesso."
        }
    }

    fun clearSyncStatus() {
        _syncStatus.value = null
    }

    fun syncWithTrakt() {
        viewModelScope.launch {
            _isSyncing.value = true
            val response = repository.synchronizeTrakt()
            _syncStatus.value = response.second
            _isSyncing.value = false
        }
    }

    fun refreshRecommendations() {
        viewModelScope.launch {
            val response = geminiService.getPersonalizedRecommendations(
                history = watched.value,
                favorites = favorites.value,
                allAvailable = allDoramas.value
            )
            _recommendations.value = response
        }
    }

    // Method to simulate releasing a new episode/title dynamically
    fun simulateNewTitleRelease(title: String, genres: String, category: String) {
        viewModelScope.launch {
            val doramaId = "sim_${System.currentTimeMillis()}"
            val newDorama = DoramaEntity(
                id = doramaId,
                title = title,
                originalTitle = "$title (Original Title)",
                overview = "Esta é uma produção recém-anunciada e adicionada via simulador de notificações no catálogo global.",
                posterPath = "https://images.unsplash.com/photo-1594909122845-11baa439b7bf?w=500", // generic poster
                backdropPath = "https://images.unsplash.com/photo-1536440136628-849c177e76a1?w=1200",
                rating = 9.0,
                releaseDate = "2026-06",
                genreIds = genres,
                category = category,
                episodesCount = 12,
                status = "Ongoing"
            )
            repository.insertOrUpdateDorama(newDorama)
            
            // Post notification
            repository.postNotification(
                title = "Novo Lançamento!",
                message = "O dorama '$title' ($category) acaba de ser adicionado! Gêneros: $genres.",
                doramaId = doramaId,
                type = "NEW_RELEASE"
            )
            
            // Prompt recommendation flow update
            refreshRecommendations()
        }
    }

    fun simulateEpisodeRelease(doramaId: String) {
        viewModelScope.launch {
            val d = repository.findDoramaById(doramaId) ?: return@launch
            val updated = d.copy(status = "Ongoing", episodesCount = d.episodesCount + 1)
            repository.insertOrUpdateDorama(updated)
            
            repository.postNotification(
                title = "Novo Episódio Disponível!",
                message = "O Episódio ${updated.episodesCount} de '${updated.title}' foi liberado!",
                doramaId = updated.id,
                type = "NEW_EPISODE"
            )
        }
    }
}
