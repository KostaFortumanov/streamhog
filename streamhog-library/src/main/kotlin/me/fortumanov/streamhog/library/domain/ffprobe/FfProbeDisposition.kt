package me.fortumanov.streamhog.library.domain.ffprobe

import com.fasterxml.jackson.annotation.JsonProperty

data class FfProbeDisposition(
    val default: Int,

    val dub: Int,

    val original: Int,

    val comment: Int,

    val lyrics: Int,

    val karaoke: Int,

    val forced: Int,

    @JsonProperty("hearing_impaired")
    val hearingImpaired: Int,

    @JsonProperty("visual_impaired")
    val visualImpaired: Int,

    @JsonProperty("clean_effects")
    val cleanEffects: Int,

    @JsonProperty("attached_pic")
    val attachedPic: Int,

    @JsonProperty("timed_thumbnails")
    val timedThumbnails: Int,

    val captions: Int,

    val descriptions: Int,

    val metadata: Int,

    val dependent: Int,

    @JsonProperty("still_image")
    val stillImage: Int,

    val multilayer: Int?,
)
