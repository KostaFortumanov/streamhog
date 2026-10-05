package me.fortumanov.streamhog.opensubtitles.domain

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class OpenSubtitlesSearchResponse(
    @JsonProperty("total_count")
    val totalCount: Int = 0,

    val data: List<OpenSubtitlesSubtitle> = emptyList(),
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class OpenSubtitlesSubtitle(
    val id: String,

    val attributes: OpenSubtitlesAttributes,
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class OpenSubtitlesAttributes(
    val language: String?,

    @JsonProperty("download_count")
    val downloadCount: Int = 0,

    @JsonProperty("hearing_impaired")
    val hearingImpaired: Boolean = false,

    @JsonProperty("foreign_parts_only")
    val foreignPartsOnly: Boolean = false,

    @JsonProperty("from_trusted")
    val fromTrusted: Boolean? = false,

    @JsonProperty("ai_translated")
    val aiTranslated: Boolean = false,

    @JsonProperty("machine_translated")
    val machineTranslated: Boolean = false,

    @JsonProperty("moviehash_match")
    val moviehashMatch: Boolean = false,

    @JsonProperty("upload_date")
    val uploadDate: String?,

    val ratings: Double?,

    val release: String?,

    val files: List<OpenSubtitlesFile> = emptyList(),
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class OpenSubtitlesFile(
    @JsonProperty("file_id")
    val fileId: Long,

    @JsonProperty("file_name")
    val fileName: String?,
)
