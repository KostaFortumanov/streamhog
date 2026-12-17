package me.fortumanov.streamhog.library.domain.api

import me.fortumanov.streamhog.library.domain.MediaItemType

data class VideoMediaItemInfoResponse(
    val id: Long,
    val type: MediaItemType,
    val durationMillis: Long,
    val title: String?,
    val overview: String?,
    val movieId: Long?,
    val tvShowId: Long?,
    val tvShowTitle: String?,
    val seasonNumber: Int?,
    val episodeNumber: Int?,
    val episodeEndNumber: Int?,
    val previousMediaItemId: Long?,
    val nextMediaItemId: Long?,
    val audioStreams: List<StreamResponse>,
    val subtitleStreams: List<StreamResponse>,
    val chapters: List<ChapterResponse>,
    val backdropUrl: String?,
    val playbackPositionMillis: Long,
    val audioStreamId: Long?,
    val subtitleStreamId: Long?,
)
