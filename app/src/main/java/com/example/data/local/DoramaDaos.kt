package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DoramaDao {
    @Query("SELECT * FROM doramas ORDER BY releaseDate DESC")
    fun getAllDoramas(): Flow<List<DoramaEntity>>

    @Query("SELECT * FROM doramas WHERE id = :id")
    suspend fun getDoramaByIdSync(id: String): DoramaEntity?

    @Query("SELECT * FROM doramas WHERE id = :id")
    fun getDoramaById(id: String): Flow<DoramaEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDoramas(doramas: List<DoramaEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDorama(dorama: DoramaEntity)

    @Update
    suspend fun updateDorama(dorama: DoramaEntity)

    @Query("SELECT * FROM doramas WHERE isFavorite = 1")
    fun getFavorites(): Flow<List<DoramaEntity>>

    @Query("SELECT * FROM doramas WHERE userWatched = 1")
    fun getWatched(): Flow<List<DoramaEntity>>

    @Query("SELECT * FROM doramas WHERE isDownloaded = 1")
    fun getDownloaded(): Flow<List<DoramaEntity>>

    // Custom List Operations
    @Query("SELECT * FROM custom_lists")
    fun getCustomLists(): Flow<List<CustomListEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomList(list: CustomListEntity): Long

    @Query("DELETE FROM custom_lists WHERE id = :listId")
    suspend fun deleteCustomList(listId: Int)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDoramaListCrossRef(crossRef: DoramaListCrossRef)

    @Query("DELETE FROM dorama_list_cross_ref WHERE listId = :listId AND doramaId = :doramaId")
    suspend fun deleteDoramaListCrossRef(listId: Int, doramaId: String)

    @Query("""
        SELECT d.* FROM doramas d 
        INNER JOIN dorama_list_cross_ref ref ON d.id = ref.doramaId 
        WHERE ref.listId = :listId
    """)
    fun getDoramasInCustomList(listId: Int): Flow<List<DoramaEntity>>

    // Notification Operations
    @Query("SELECT * FROM notification_logs ORDER BY timestamp DESC")
    fun getNotificationLogs(): Flow<List<NotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity)

    @Query("UPDATE notification_logs SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationAsRead(id: Int)

    @Query("DELETE FROM notification_logs")
    suspend fun clearNotifications()

    // Trakt Operations
    @Query("SELECT * FROM trakt_profile LIMIT 1")
    fun getTraktProfile(): Flow<TraktProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTraktProfile(profile: TraktProfileEntity)

    @Query("DELETE FROM trakt_profile")
    suspend fun deleteTraktProfile()
}
