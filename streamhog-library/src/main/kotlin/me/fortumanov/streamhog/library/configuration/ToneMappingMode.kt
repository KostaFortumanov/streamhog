package me.fortumanov.streamhog.library.configuration

enum class ToneMappingMode {
    NONE,

    /** `tonemap_vaapi`, requires hardware acceleration and a driver supporting HDR (Intel), not Mesa/AMD. */
    VAAPI,

    /** `libplacebo` on its own Vulkan instance, works with and without hardware acceleration. */
    LIBPLACEBO,
}
