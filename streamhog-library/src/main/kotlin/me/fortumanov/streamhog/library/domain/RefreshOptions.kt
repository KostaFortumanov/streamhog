package me.fortumanov.streamhog.library.domain

data class RefreshOptions(
    val replaceMetadata: Boolean,
    val replaceImages: Boolean,
) {

    val shouldFetch: Boolean
        get() = replaceMetadata || replaceImages
}
