package me.fortumanov.streamhog.tmdb.domain

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbImages(
    val backdrops: List<TmdbImage>,
    val logos: List<TmdbImage>,
    val posters: List<TmdbImage>,
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class TmdbImage(
    @JsonProperty("file_path")
    val filePath: String,

    @JsonProperty("vote_average")
    val voteAverage: Double,

    @JsonProperty("vote_count")
    val voteCount: Int,

    @JsonProperty("width")
    val width: Int,

    @JsonProperty("height")
    val height: Int,

    @JsonProperty("aspect_ratio")
    val aspectRatio: Double,

    @JsonProperty("iso_3166_1")
    val iso31661: String?,

    @JsonProperty("iso_639_1")
    val iso6391: String?,
) {

    val url: String
        get() = "${TmdbUrls.BASE_IMAGE_URL}$filePath"
}
