package ir.sajadrj.ZamanNegar.data.repository

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import ir.sajadrj.ZamanNegar.data.local.LandmarkDao
import ir.sajadrj.ZamanNegar.data.local.toEntity
import ir.sajadrj.ZamanNegar.data.remote.SavedLandmarkDto
import ir.sajadrj.ZamanNegar.data.remote.UserStatsDto
import ir.sajadrj.ZamanNegar.data.remote.WikipediaApi
import ir.sajadrj.ZamanNegar.domain.model.Landmark
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LandmarkRepository @Inject constructor(
    private val wikiApi: WikipediaApi,
    private val supabase: SupabaseClient,
    private val dao: LandmarkDao
) {
    fun getSavedLandmarksFlow(): Flow<List<Landmark>> {
        return dao.getSavedLandmarksFlow().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun ensureUserSession(): String? {
        return try {
            val currentUser = supabase.auth.currentUserOrNull()
            if (currentUser != null) {
                return currentUser.id
            }
            supabase.auth.signInAnonymously()
            supabase.auth.currentUserOrNull()?.id
        } catch (e: Exception) {
            supabase.auth.currentUserOrNull()?.id
        }
    }

    suspend fun syncFromCloud() {
        val userId = ensureUserSession() ?: return
        try {
            val unsynced = dao.getUnsyncedLandmarks()
            unsynced.forEach { entity ->
                val dto = SavedLandmarkDto(
                    userId = userId,
                    wikiPageId = entity.wikiPageId,
                    title = entity.title,
                    summary = entity.summary,
                    lat = entity.lat,
                    lng = entity.lng,
                    imageUrl = entity.imageUrl,
                    isVisited = entity.isVisited,
                    userNotes = entity.userNotes
                )
                supabase.from("saved_landmarks").upsert(dto)
                dao.upsertLandmark(entity.copy(isSynced = true))
            }

            val cloudList = supabase.from("saved_landmarks")
                .select { filter { eq("user_id", userId) } }
                .decodeList<SavedLandmarkDto>()

            val entities = cloudList.map { dto ->
                Landmark(
                    wikiPageId = dto.wikiPageId,
                    title = dto.title,
                    summary = dto.summary ?: "",
                    lat = dto.lat,
                    lng = dto.lng,
                    imageUrl = dto.imageUrl,
                    isSaved = true,
                    isVisited = dto.isVisited,
                    userNotes = dto.userNotes
                ).toEntity(isSynced = true)
            }
            dao.insertAll(entities)
        } catch (_: Exception) {
        }
    }

    suspend fun fetchLandmarksAround(lat: Double, lng: Double): Result<List<Landmark>> {
        return try {
            val response = wikiApi.getNearbyLandmarks(coords = "$lat|$lng")
            val localSavedMap = dao.getSavedLandmarksFlow().first().associateBy { it.wikiPageId }

            val landmarks = response.query?.pages?.values?.mapNotNull { page ->
                val coord = page.coordinates.firstOrNull { it.primary != null } ?: page.coordinates.firstOrNull() ?: return@mapNotNull null
                val savedItem = localSavedMap[page.pageId]
                Landmark(
                    wikiPageId = page.pageId,
                    title = page.title,
                    summary = page.extract?.takeIf { it.isNotBlank() }
                        ?: "توضیحات مختصری برای این مکان در ویکی‌پدیا ثبت نشده است.",
                    lat = coord.lat,
                    lng = coord.lon,
                    imageUrl = page.thumbnail?.source,
                    isSaved = savedItem?.isSaved ?: false,
                    isVisited = savedItem?.isVisited ?: false,
                    userNotes = savedItem?.userNotes
                )
            } ?: emptyList()

            Result.success(landmarks)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveLandmark(landmark: Landmark, isVisited: Boolean, userNotes: String? = landmark.userNotes): Result<Unit> {
        val updated = landmark.copy(isSaved = true, isVisited = isVisited || landmark.isVisited, userNotes = userNotes)
        dao.upsertLandmark(updated.toEntity(isSynced = false))

        return try {
            val userId = ensureUserSession() ?: return Result.success(Unit)
            val dto = SavedLandmarkDto(
                userId = userId,
                wikiPageId = updated.wikiPageId,
                title = updated.title,
                summary = updated.summary,
                lat = updated.lat,
                lng = updated.lng,
                imageUrl = updated.imageUrl,
                isVisited = updated.isVisited,
                userNotes = updated.userNotes
            )
            supabase.from("saved_landmarks").upsert(dto)
            dao.upsertLandmark(updated.toEntity(isSynced = true))
            updateUserStats(userId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun deleteLandmark(landmark: Landmark): Result<Unit> {
        dao.deleteByWikiPageId(landmark.wikiPageId)
        return try {
            val userId = ensureUserSession() ?: return Result.success(Unit)
            supabase.from("saved_landmarks").delete {
                filter {
                    eq("user_id", userId)
                    eq("wiki_page_id", landmark.wikiPageId)
                }
            }
            updateUserStats(userId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.success(Unit)
        }
    }

    private suspend fun updateUserStats(userId: String) {
        try {
            val allSaved = dao.getSavedLandmarksFlow().first()
            val discoveredCount = allSaved.size
            val visitedCount = allSaved.count { it.isVisited }
            val rank = calculateRank(visitedCount, discoveredCount)

            supabase.from("user_stats").upsert(
                UserStatsDto(
                    userId = userId,
                    totalDiscovered = discoveredCount,
                    totalVisited = visitedCount,
                    explorerRank = rank
                )
            )
        } catch (_: Exception) {
        }
    }

    fun calculateRank(visited: Int, discovered: Int): String {
        return when {
            visited >= 15 -> "استاد تاریخ و زمان"
            visited >= 7 -> "جهانگرد کهن"
            visited >= 3 || discovered >= 10 -> "تاریخ‌دان محلی"
            discovered >= 1 -> "کاوشگر کنجکاو"
            else -> "کاوشگر تازه‌کار"
        }
    }

    fun getCurrentUserEmail(): String? {
        val user = supabase.auth.currentUserOrNull()
        return if (user != null && !user.email.isNullOrBlank()) user.email else null
    }

    fun isUserLoggedInWithEmail(): Boolean {
        val user = supabase.auth.currentUserOrNull()
        return user != null && !user.email.isNullOrBlank()
    }

    suspend fun signUpWithEmail(userEmail: String, userPassword: String): Result<Unit> {
        return try {
            supabase.auth.signUpWith(Email) {
                email = userEmail
                password = userPassword
            }
            syncFromCloud()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signInWithEmail(userEmail: String, userPassword: String): Result<Unit> {
        return try {
            supabase.auth.signInWith(Email) {
                email = userEmail
                password = userPassword
            }
            syncFromCloud()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signOut(): Result<Unit> {
        return try {
            supabase.auth.signOut()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
