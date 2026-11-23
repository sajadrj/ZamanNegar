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
    @SerialName("is_visited") val isVisited: Boolean = false
)