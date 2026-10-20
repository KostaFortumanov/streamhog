package me.fortumanov.streamhog.library.domain

import org.springframework.data.domain.Sort

data class LibraryItemFilter(
    val watchStatus: WatchStatusFilter = WatchStatusFilter.ALL,
    val genres: List<String> = emptyList(),
    val yearFrom: Int? = null,
    val yearTo: Int? = null,
    val parentalRatings: List<String> = emptyList(),
    val sort: LibraryItemSort = LibraryItemSort.TITLE,
    val direction: Sort.Direction = Sort.Direction.ASC,
)
