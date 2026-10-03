package me.fortumanov.streamhog.configuration.service

import me.fortumanov.streamhog.configuration.domain.ConfigKeys
import me.fortumanov.streamhog.configuration.domain.HardwareAcceleration
import me.fortumanov.streamhog.configuration.domain.SoftwarePreset
import me.fortumanov.streamhog.configuration.domain.ToneMappingMode
import org.springframework.stereotype.Component

@Component
class TranscodingVideoConfiguration internal constructor(private val config: ConfigurationProvider) {

    private val keys = ConfigKeys.TranscodingVideo

    val hardwareAcceleration: HardwareAcceleration
        get() = config.getEnum(keys.HARDWARE_ACCELERATION)

    val vaapiDevice: String
        get() = config.getString(keys.VAAPI_DEVICE)

    val hardwareDecodeCodecs: Set<String>
        get() = config.getList(keys.HARDWARE_DECODE_CODECS).toSet()

    val quality: Int
        get() = config.getInt(keys.QUALITY)

    val softwarePreset: SoftwarePreset
        get() = config.getEnum(keys.SOFTWARE_PRESET)

    val extraEncoderArgs: List<String>
        get() = config.getList(keys.EXTRA_ENCODER_ARGS)

    val maxHeight: Int
        get() = config.getInt(keys.MAX_HEIGHT)

    val toneMappingMode: ToneMappingMode
        get() = config.getEnum(keys.TONE_MAPPING_MODE)

    val toneMappingAlgorithm: String
        get() = config.getString(keys.TONE_MAPPING_ALGORITHM)
}
