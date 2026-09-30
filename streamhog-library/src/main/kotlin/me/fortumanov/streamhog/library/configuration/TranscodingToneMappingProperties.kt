package me.fortumanov.streamhog.library.configuration

data class TranscodingToneMappingProperties(
    val mode: ToneMappingMode = ToneMappingMode.NONE,
    /** libplacebo tone mapping curve, e.g. bt.2390, bt.2446a, spline, hable, reinhard, mobius. */
    val algorithm: String = "bt.2390",
)
