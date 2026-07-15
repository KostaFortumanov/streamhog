package me.fortumanov.streamhog.library.domain

import jakarta.persistence.*

@Entity
@Table(name = "media_item_streams")
data class MediaItemStream(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long,

    @Column(name = "index")
    val index: Int,

    @Column(name = "codec")
    val codec: String,

    @Column(name = "type")
    @Enumerated(EnumType.STRING)
    val type: MediaStreamType,

    @ManyToOne
    @JoinColumn(name = "media_item_id")
    val mediaItem: MediaItem,

    @Column(name = "profile")
    val profile: String? = null,

    @Column(name = "level")
    val level: Int? = null,

    @Column(name = "codec_tag")
    val codecTag: String? = null,

    @Column(name = "width")
    val width: Int? = null,

    @Column(name = "height")
    val height: Int? = null,

    @Column(name = "aspect_ratio")
    val aspectRatio: String? = null,

    @Column(name = "anamorphic")
    val anamorphic: Boolean = false,

    @Column(name = "interlaced")
    val interlaced: Boolean = false,

    @Column(name = "average_frame_rate")
    val averageFrameRate: Float? = null,

    @Column(name = "real_frame_rate")
    val realFrameRate: Float? = null,

    @Column(name = "bitrate")
    val bitrate: Long? = null,

    @Column(name = "bit_depth")
    val bitDepth: Int? = null,

    @Column(name = "video_range")
    @Enumerated(EnumType.STRING)
    val videoRange: VideoRange? = null,

    @Column(name = "video_range_type")
    @Enumerated(EnumType.STRING)
    val videoRangeType: VideoRangeType? = null,

    @Column(name = "color_space")
    val colorSpace: String? = null,

    @Column(name = "color_transfer")
    val colorTransfer: String? = null,

    @Column(name = "color_primaries")
    val colorPrimaries: String? = null,

    @Column(name = "pixel_format")
    val pixelFormat: String? = null,

    @Column(name = "sample_rate")
    val sampleRate: String? = null,

    @Column(name = "channels")
    val channels: Int? = null,

    @Column(name = "channel_layout")
    val channelLayout: String? = null,

    @Column(name = "is_default")
    val default: Boolean,

    @Column(name = "is_forced")
    val forced: Boolean,

    @Column(name = "hearing_impaired")
    val hearingImpaired: Boolean,

    @Column(name = "language")
    val language: String?,

    @Column(name = "title")
    val title: String?,

    @Column(name = "is_external")
    val external: Boolean,

    @Column(name = "path")
    val path: String?,
)
