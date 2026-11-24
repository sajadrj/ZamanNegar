package ir.sajadrj.ZamanNegar.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import ir.sajadrj.ZamanNegar.domain.model.Landmark

@Entity(tableName = "landmarks")
data class LandmarkEntity(
    @PrimaryKey val wikiPageId: Long,
    val title: String,
    val summary: String,
    val lat: Double,
    val lng: Double,
    val imageUrl: String?,
    val isSaved: Boolean,
    val isVisited: Boolean,
    val userNotes: String? = null,
    val era: String = "نامشخص",
    val category: String = "عمومی",
    val isSynced: Boolean = true
) {
    fun toDomain() = Landmark(
        wikiPageId = wikiPageId,
        title = title,
        summary = summary,
        lat = lat,
        lng = lng,
        imageUrl = imageUrl,
        isSaved = isSaved,
        isVisited = isVisited,
        userNotes = userNotes,
        era = era,
        category = category
    )
}

fun Landmark.toEntity(isSynced: Boolean = true) = LandmarkEntity(
    wikiPageId = wikiPageId,
    title = title,
    summary = summary,
    lat = lat,
    lng = lng,
    imageUrl = imageUrl,
    isSaved = isSaved,
    isVisited = isVisited,
    userNotes = userNotes,
    era = era,
    category = category,
    isSynced = isSynced
)
