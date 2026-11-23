package ir.sajadrj.ZamanNegar.data.repository

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import ir.sajadrj.ZamanNegar.data.remote.SavedLandmarkDto
import ir.sajadrj.ZamanNegar.data.remote.WikipediaApi
import ir.sajadrj.ZamanNegar.domain.model.Landmark
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LandmarkRepository @Inject constructor(
    private val wikiApi: WikipediaApi,
    private val supabase: SupabaseClient
) {
    suspend fun ensureUserSession(): String? {
        return try {
            val currentUser = supabase.auth.currentUserOrNull()
            if (currentUser != null) {
                currentUser.id
            } else {
                supabase.auth.signInAnonymously()
                supabase.auth.currentUserOrNull()?.id
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun fetchLandmarksAround(lat: Double, lng: Double): Result<List<Landmark>> {
        return try {
            val response = wikiApi.getNearbyLandmarks(coords = "$lat|$lng")
            val savedIds = getSavedLandmarkIds()

            val landmarks = response.query?.pages?.values?.mapNotNull { page ->
                val coord = page.coordinates.firstOrNull() ?: return@mapNotNull null
                Landmark(
                    wikiPageId = page.pageId,
                    title = page.title,
                    summary = page.extract?.takeIf { it.isNotBlank() }
                        ?: "توضیحات مختصری برای این مکان در ویکی‌پدیا ثبت نشده است.",
                    lat = coord.lat,
                    lng = coord.lon,
                    imageUrl = page.thumbnail?.source,
                    isSaved = savedIds.contains(page.pageId)
                )
            } ?: emptyList()

            Result.success(landmarks)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun getSavedLandmarkIds(): Set<Long> {
        return try {
            val userId = ensureUserSession() ?: return emptySet()
            supabase.from("saved_landmarks")
                .select {
                    filter { eq("user_id", userId) }
                }
                .decodeList<SavedLandmarkDto>()
                .map { it.wikiPageId }
                .toSet()
        } catch (e: Exception) {
            emptySet()
        }
    }

    suspend fun saveLandmarkToCloud(landmark: Landmark, isVisited: Boolean = false): Result<Unit> {
        return try {
            val userId = ensureUserSession()
                ?: return Result.failure(IllegalStateException("احراز هویت انجام نشد"))

            val dto = SavedLandmarkDto(
                userId = userId,
                wikiPageId = landmark.wikiPageId,
                title = landmark.title,
                summary = landmark.summary,
                lat = landmark.lat,
                lng = landmark.lng,
                imageUrl = landmark.imageUrl,
                isVisited = isVisited
            )
            supabase.from("saved_landmarks").upsert(dto)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}