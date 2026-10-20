package me.fortumanov.streamhog.library.domain

enum class LibraryItemSort(val property: String) {
    TITLE("sortTitle"),
    RELEASE_DATE("releaseDate"),
    DATE_ADDED("dateAdded"),
    RATING("communityRating"),
    RUNTIME("durationMillis"),
}
