package me.fortumanov.streamhog.library.configuration

data class TranscodingVideoProperties(
    val hardwareAcceleration: HardwareAcceleration = HardwareAcceleration.NONE,
    val vaapiDevice: String = "/dev/dri/renderD128",
    /** Codecs the GPU can decode, others are decoded in software and uploaded. */
    val hardwareDecodeCodecs: Set<String> = setOf("h264", "hevc", "vp9", "av1", "mpeg2video"),
    val encoder: String = "libx264",
    val encoderArgs: List<String> = listOf("-preset", "veryfast", "-crf", "23", "-profile:v", "high"),
    val maxHeight: Int = 1080,
    val toneMapping: TranscodingToneMappingProperties = TranscodingToneMappingProperties(),
)
