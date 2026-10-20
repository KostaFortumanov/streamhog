package me.fortumanov.streamhog.library.domain

import me.fortumanov.streamhog.library.domain.external.ExternalIds

sealed class ImageOwner(
    val allowedTypes: List<ImageType>,
    val directory: String,
) {

    class LibraryOwner(val library: Library) : ImageOwner(listOf(ImageType.THUMBNAIL), "libraries")

    class MovieOwner(val movie: Movie) : ImageOwner(ImageType.entries, "movies")

    class TvShowOwner(val tvShow: TvShow) : ImageOwner(ImageType.entries, "tv")

    class SeasonOwner(val season: Season) : ImageOwner(listOf(ImageType.POSTER), "tv")

    class EpisodeOwner(val episode: Episode) : ImageOwner(listOf(ImageType.THUMBNAIL), "tv")

    val imageTarget: ImageTarget?
        get() = when (this) {
            is LibraryOwner -> null
            is MovieOwner -> ImageTarget.MOVIE
            is TvShowOwner -> ImageTarget.TV_SHOW
            is SeasonOwner -> ImageTarget.SEASON
            is EpisodeOwner -> ImageTarget.EPISODE
        }

    fun ownedImage(type: ImageType): Image? = when (this) {
        is LibraryOwner -> library.image?.takeIf { library.customImage }
        is MovieOwner -> movie.imageOfType(type)
        is TvShowOwner -> tvShow.imageOfType(type)
        is SeasonOwner -> season.image
        is EpisodeOwner -> episode.image
    }

    val externalIds: ExternalIds
        get() = when (this) {
            is LibraryOwner -> emptyMap()
            is MovieOwner -> movie.externalIds
            is TvShowOwner -> tvShow.externalIds
            is SeasonOwner -> season.tvShow.externalIds
            is EpisodeOwner -> episode.season.tvShow.externalIds
        }

    val episodeOrder: EpisodeOrder
        get() = when (this) {
            is SeasonOwner -> season.tvShow.episodeOrder
            is EpisodeOwner -> episode.season.tvShow.episodeOrder
            else -> EpisodeOrder.AIRED
        }
}

private fun Movie.imageOfType(type: ImageType): Image? = when (type) {
    ImageType.POSTER -> poster
    ImageType.BACKDROP -> backdrop
    ImageType.THUMBNAIL -> thumbnail
    ImageType.LOGO -> logo
}

private fun TvShow.imageOfType(type: ImageType): Image? = when (type) {
    ImageType.POSTER -> poster
    ImageType.BACKDROP -> backdrop
    ImageType.THUMBNAIL -> thumbnail
    ImageType.LOGO -> logo
}
