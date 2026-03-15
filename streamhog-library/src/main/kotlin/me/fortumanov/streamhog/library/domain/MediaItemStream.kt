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
    val profile: String?,

    @Column(name = "level")
    val level: Int?,

    @Column(name = "codec_tag")
    val codecTag: String?,

    @Column(name = "width")
    val width: Int?,

    @Column(name = "height")
    val height: Int?,

    @Column(name = "aspect_ratio")
    val aspectRatio: String?,

    @Column(name = "anamorphic")
    val anamorphic: Boolean,

    @Column(name = "interlaced")
    val interlaced: Boolean,

    @Column(name = "average_frame_rate")
    val averageFrameRate: Float?,

    @Column(name = "real_frame_rate")
    val realFrameRate: Float?,

    @Column(name = "bitrate")
    val bitrate: Long?,

    @Column(name = "bit_depth")
    val bitDepth: Int?,

    @Enumerated(EnumType.STRING)
    @Column(name = "video_range")
    val videoRange: VideoRange?,

    @Enumerated(EnumType.STRING)
    @Column(name = "video_range_type")
    val videoRangeType: VideoRangeType?,

    @Column(name = "color_space")
    val colorSpace: String?,

    @Column(name = "color_transfer")
    val colorTransfer: String?,

    @Column(name = "color_primaries")
    val colorPrimaries: String?,

    @Column(name = "pixel_format")
    val pixelFormat: String?,

    @Column(name = "sample_rate")
    val sampleRate: String?,

    @Column(name = "channels")
    val channels: Int?,

    @Column(name = "channel_layout")
    val channelLayout: String?,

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
)
