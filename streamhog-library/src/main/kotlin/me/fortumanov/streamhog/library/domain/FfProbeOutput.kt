package me.fortumanov.streamhog.library.domain

import com.fasterxml.jackson.annotation.JsonProperty

data class FfProbeOutput(
    val streams: List<FfProbeStream> = emptyList(),
    val chapters: List<FfProbeChapter> = emptyList(),
    val format: FfProbeFormat,
)

data class FfProbeStream(
    val index: Int,

    @JsonProperty("codec_name")
    val codecName: String? = null,

    @JsonProperty("codec_long_name")
    val codecLongName: String? = null,

    val profile: String? = null,

    @JsonProperty("codec_type")
    val codecType: String? = null,

    @JsonProperty("codec_tag")
    val codecTag: String,

    @JsonProperty("codec_tag_string")
    val codecTagString: String,

    // --- Video ---
    val width: Int? = null,

    val height: Int? = null,

    @JsonProperty("coded_width")
    val codedWidth: Int? = null,

    @JsonProperty("coded_height")
    val codedHeight: Int? = null,

    @JsonProperty("closed_captions")
    val closedCaptions: Int? = null,

    @JsonProperty("has_b_frames")
    val hasBFrames: Int? = null,

    @JsonProperty("sample_aspect_ratio")
    val sampleAspectRatio: String? = null,

    @JsonProperty("display_aspect_ratio")
    val displayAspectRatio: String? = null,

    @JsonProperty("pix_fmt")
    val pixelFormat: String? = null,

    val level: Int? = null,

    @JsonProperty("color_range")
    val colorRange: String? = null,

    @JsonProperty("color_space")
    val colorSpace: String? = null,

    @JsonProperty("color_transfer")
    val colorTransfer: String? = null,

    @JsonProperty("color_primaries")
    val colorPrimaries: String? = null,

    @JsonProperty("chroma_location")
    val chromaLocation: String? = null,

    @JsonProperty("field_order")
    val fieldOrder: String? = null,

    val refs: Int? = null,
    // ---

    // --- Audio ---
    @JsonProperty("sample_fmt")
    val sampleFormat: String? = null,

    @JsonProperty("sample_rate")
    val sampleRate: String? = null,

    val channels: Int? = null,

    @JsonProperty("channel_layout")
    val channelLayout: String? = null,

    @JsonProperty("bits_per_sample")
    val bitsPerSample: Int? = null,

    @JsonProperty("initial_padding")
    val initialPadding: Int? = null,

    val id: String? = null,
    // ---

    @JsonProperty("r_frame_rate")
    val realFrameRate: String? = null,

    @JsonProperty("avg_frame_rate")
    val averageFrameRate: String? = null,

    @JsonProperty("time_base")
    val timeBase: String? = null,

    @JsonProperty("start_pts")
    val startPts: Long? = null,

    @JsonProperty("start_time")
    val startTime: String? = null,

    @JsonProperty("duration_ts")
    val durationTs: Long? = null,

    val duration: String? = null,

    @JsonProperty("bit_rate")
    val bitRate: String? = null,

    @JsonProperty("max_bit_rate")
    val maxBitRate: String? = null,

    @JsonProperty("bits_per_raw_sample")
    val bitsPerRawSample: String? = null,

    @JsonProperty("nb_frames")
    val nbFrames: String? = null,

    @JsonProperty("nb_read_frames")
    val nbReadFrames: String? = null,

    @JsonProperty("nb_read_packets")
    val nbReadPackets: String? = null,

    val disposition: FfProbeDisposition? = null,

    val tags: Map<String, String> = emptyMap(),
) {

    val interlaced: Boolean
        get() = !fieldOrder.isNullOrBlank() && !fieldOrder.equals("progressive", ignoreCase = true)

    val default: Boolean
        get() = disposition?.default == 1

    val forced: Boolean
        get() = disposition?.forced == 1

    val hearingImpaired: Boolean
        get() = disposition?.hearingImpaired == 1
}

data class FfProbeChapter(
    @JsonProperty("start_time")
    val startTime: String,

    val tags: Map<String, String> = emptyMap(),
)

data class FfProbeFormat(
    @JsonProperty("format_name")
    val formatName: String,

    val duration: String? = null,

    val size: String? = null,

    @JsonProperty("bit_rate")
    val bitrate: String? = null,
)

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

    val multilayer: Int,
)
