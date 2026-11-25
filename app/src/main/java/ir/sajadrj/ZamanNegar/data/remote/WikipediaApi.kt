package ir.sajadrj.ZamanNegar.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

interface WikipediaApi {
    @GET("w/api.php")
    suspend fun getNearbyLandmarks(
        @Query("action") action: String = "query",
        @Query("generator") generator: String = "geosearch",
        @Query("ggscoord") coords: String,
        @Query("ggsradius") radius: Int = 10000,
        @Query("ggslimit") limit: Int = 50,
        @Query("prop") prop: String = "coordinates|pageimages|extracts",
        @Query("pithumbsize") thumbSize: Int = 500,
        @Query("exintro") exIntro: Int = 1,
        @Query("explaintext") exPlainText: Int = 1,
        @Query("exsentences") exSentences: Int = 4,
        @Query("format") format: String = "json"
    ): WikiGeoResponse
}

@Serializable
data class WikiGeoResponse(
    val query: WikiQuery? = null
)

@Serializable
data class WikiQuery(
    val pages: Map<String, WikiPageDto> = emptyMap()
)

@Serializable
data class WikiPageDto(
    @SerialName("pageid") val pageId: Long,
    val title: String,
    val extract: String? = null,
    val coordinates: List<WikiCoordinate> = emptyList(),
    val thumbnail: WikiThumbnail? = null
)

@Serializable
data class WikiCoordinate(
    val lat: Double,
    val lon: Double,
    val primary: String? = null
)

@Serializable
data class WikiThumbnail(
    val source: String
)
