package ir.sajadrj.ZamanNegar.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface LandmarkDao {
    @Query("SELECT * FROM landmarks WHERE isSaved = 1 OR isVisited = 1 ORDER BY wikiPageId DESC")
    fun getSavedLandmarksFlow(): Flow<List<LandmarkEntity>>

    @Query("SELECT wikiPageId FROM landmarks WHERE isSaved = 1 OR isVisited = 1")
    suspend fun getSavedIds(): List<Long>

    @Query("SELECT * FROM landmarks WHERE isSynced = 0")
    suspend fun getUnsyncedLandmarks(): List<LandmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(landmarks: List<LandmarkEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLandmark(landmark: LandmarkEntity)

    @Query("DELETE FROM landmarks WHERE wikiPageId = :wikiPageId")
    suspend fun deleteByWikiPageId(wikiPageId: Long)
}
