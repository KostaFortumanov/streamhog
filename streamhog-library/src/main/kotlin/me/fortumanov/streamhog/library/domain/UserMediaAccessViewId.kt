package me.fortumanov.streamhog.library.domain

@Suppress("unused")
data class UserMediaAccessViewId(
    val userId: Long = 0,
    val libraryId: Long = 0,
    val mediaItemId: Long = 0,
)
