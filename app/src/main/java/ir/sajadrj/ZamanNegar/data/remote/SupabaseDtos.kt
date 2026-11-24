package ir.sajadrj.ZamanNegar.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SavedLandmarkDto(
    val id: String? = null,
    @SerialName("user_id") val userId: String,
    @SerialName("wiki_page_id") val wikiPageId: Long,
    val title: String,
    val summary: String? = null,
    val lat: Double,
    val lng: Double,
    @SerialName("image_url") val imageUrl: String? = null,
    val language: String = "fa",
    @SerialName("is_visited") val isVisited: Boolean = false,
    @SerialName("user_notes") val userNotes: String? = null
)


@Serializable
data class UserStatsDto(
    @SerialName("user_id") val userId: String,
    @SerialName("total_discovered") val totalDiscovered: Int,
    @SerialName("total_visited") val totalVisited: Int,
    @SerialName("explorer_rank") val explorerRank: String
)
