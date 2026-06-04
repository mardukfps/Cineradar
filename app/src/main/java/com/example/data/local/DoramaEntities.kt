package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "doramas")
data class DoramaEntity(
    @PrimaryKey val id: String, // TMDB ID, MDL ID, or custom ID
    val title: String,
    val originalTitle: String,
    val overview: String,
    val posterPath: String?,
    val backdropPath: String?,
    val rating: Double, // Rating from TMDb/MDL (e.g. 8.4)
    val releaseDate: String,
    val genreIds: String, // Comma separated, e.g. "Drama,Romance,Comedy"
    val category: String, // "K-Drama", "J-Drama", "C-Drama", "T-Drama"
    val episodesCount: Int,
    val status: String, // "Ongoing", "Completed", "Upcoming"
    
    // User data
    val userWatched: Boolean = false,
    val userRating: Float? = null, // user rating (1 to 10)
    val userNotes: String? = null,
    val userRecommendation: String? = null, // Recommended ("Loved it", "Meh", "Not Recommended")
    
    // Offline / Custom attributes
    val isDownloaded: Boolean = false,
    val isFavorite: Boolean = false,
    val lastWatchedEpisode: Int = 0,
    val syncPending: Boolean = false // If progressive changes need to be pushed to Trakt
)

@Entity(tableName = "custom_lists")
data class CustomListEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String
)

@Entity(tableName = "dorama_list_cross_ref", primaryKeys = ["listId", "doramaId"])
data class DoramaListCrossRef(
    val listId: Int,
    val doramaId: String
)

@Entity(tableName = "notification_logs")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val doramaId: String? = null,
    val type: String, // "NEW_EPISODE", "NEW_RELEASE"
    val isRead: Boolean = false
)

@Entity(tableName = "trakt_profile")
data class TraktProfileEntity(
    @PrimaryKey val username: String,
    val accessToken: String?,
    val connectedAt: Long = System.currentTimeMillis(),
    val isSyncEnabled: Boolean = true
)
