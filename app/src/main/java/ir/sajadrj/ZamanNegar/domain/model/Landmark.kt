package ir.sajadrj.ZamanNegar.domain.model

data class Landmark(
    val wikiPageId: Long,
    val title: String,
    val summary: String,
    val lat: Double,
    val lng: Double,
    val imageUrl: String?,
    val isSaved: Boolean = false,
    val isVisited: Boolean = false,
    val userNotes: String? = null,
    val era: String = "نامشخص",
    val category: String = "عمومی"
)
