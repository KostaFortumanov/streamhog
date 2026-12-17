package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.*
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
interface EpisodeRepository : JpaRepository<Episode, Long> {

    fun findByMediaItemId(mediaItemId: Long): Episode?

    @Query("select e from Episode e join fetch e.season join fetch e.mediaItem where e.season.id = :seasonId order by e.number")
    fun findBySeasonId(seasonId: Long): List<Episode>

    @Query("select e.mediaItem.id from Episode e where e.season.id = :seasonId")
    fun findMediaItemIdsBySeasonId(seasonId: Long): List<Long>

    @Query("select e.mediaItem.id from Episode e where e.season.tvShow.id = :tvShowId")
    fun findMediaItemIdsByTvShowId(tvShowId: Long): List<Long>

    @Query(
        """select distinct mil.library from Episode e
        join MediaItemLibrary mil on mil.mediaItem = e.mediaItem
        where e.season.tvShow.id = :tvShowId
        """
    )
    fun findLibrariesByTvShowId(tvShowId: Long): List<Library>

    @Query(
        """select distinct e.season.tvShow from Episode e
        join MediaItemLibrary mil on mil.mediaItem = e.mediaItem
        where mil.library.id = :libraryId
        """
    )
    fun findTvShowsByLibraryId(libraryId: Long): List<TvShow>

    @Query(
        """select new me.fortumanov.streamhog.library.domain.SeasonUnwatchedCount(
            e.season.id,
            count(e.id)
        )
        from Episode e
            left join WatchHistory wh on e.mediaItem.id = wh.mediaItem.id and wh.user.id = :userId
        where e.season.tvShow.id = :tvShowId and coalesce(wh.watched, false) = false
        group by e.season.id
        """
    )
    fun countUnwatchedBySeason(tvShowId: Long, userId: Long): List<SeasonUnwatchedCount>

    @Query(
        """select e.mediaItem.id 
        from Episode e
        where e.season.tvShow.id = :tvShowId and (e.season.number, e.number) > (:season, :episode)
        order by e.season.number, e.number
        limit 1
        """
    )
    fun findNextEpisodeMediaItemId(tvShowId: Long, season: Int, episode: Int): Long?

    @Query(
        """select new me.fortumanov.streamhog.library.domain.MediaItemWithWatchHistory(
            e.mediaItem.id,
            e.mediaItem.type,
            e.mediaItem.durationMillis,
            coalesce(wh.playbackPositionMillis, 0),
            coalesce(wh.watched, false),
            coalesce(wh.continueWatching, false),
            wh.lastPlayed,
            e.releaseDate,
            e.overview,
            null,
            null,
            null,
            e.season.tvShow.id,
            e.season.tvShow.title,
            e.season.tvShow.thumbnail.id,
            e.season.number,
            e.id,
            e.number,
            e.endNumber,
            e.image.id,
            e.title
        ) from Episode e
            left join WatchHistory wh on e.mediaItem.id = wh.mediaItem.id and wh.user.id = :userId
            where e.season.id = :seasonId and e.number > :episodeNumber
            order by e.number
            """
    )
    fun findInSeasonAfterEpisode(seasonId: Long, episodeNumber: Int, userId: Long): List<MediaItemWithWatchHistory>

    @Query(
        """select new me.fortumanov.streamhog.library.domain.MediaItemWithWatchHistory(
            e.mediaItem.id,
            e.mediaItem.type,
            e.mediaItem.durationMillis,
            coalesce(wh.playbackPositionMillis, 0),
            coalesce(wh.watched, false),
            coalesce(wh.continueWatching, false),
            wh.lastPlayed,
            e.releaseDate,
            e.overview,
            null,
            null,
            null,
            e.season.tvShow.id,
            e.season.tvShow.title,
            e.season.tvShow.thumbnail.id,
            e.season.number,
            e.id,
            e.number,
            e.endNumber,
            e.image.id,
            e.title
        ) from Episode e
            left join WatchHistory wh on e.mediaItem.id = wh.mediaItem.id and wh.user.id = :userId
            where e.season.id = :seasonId
            order by e.number
            """
    )
    fun findAllInSeason(seasonId: Long, userId: Long): List<MediaItemWithWatchHistory>

    @Query(
        """select new me.fortumanov.streamhog.library.domain.MediaItemWithWatchHistory(
            e.mediaItem.id,
            e.mediaItem.type,
            e.mediaItem.durationMillis,
            coalesce(wh.playbackPositionMillis, 0),
            coalesce(wh.watched, false),
            coalesce(wh.continueWatching, false),
            wh.lastPlayed,
            e.releaseDate,
            e.overview,
            null,
            null,
            null,
            e.season.tvShow.id,
            e.season.tvShow.title,
            e.season.tvShow.thumbnail.id,
            e.season.number,
            e.id,
            e.number,
            e.endNumber,
            e.image.id,
            e.title
        ) from Episode e
            left join WatchHistory wh on e.mediaItem.id = wh.mediaItem.id and wh.user.id = :userId
            where e.season.tvShow.id = :tvShowId
            and exists (select 1 from EpisodePerson ep where ep.episode = e and ep.person.id = :personId)
            order by e.season.number, e.number
            """
    )
    fun findAllForPersonInTvShow(personId: Long, tvShowId: Long, userId: Long): List<MediaItemWithWatchHistory>

    @Query(
        """select new me.fortumanov.streamhog.library.domain.MediaItemWithWatchHistory(
            e.mediaItem.id,
            e.mediaItem.type,
            e.mediaItem.durationMillis,
            coalesce(wh.playbackPositionMillis, 0),
            coalesce(wh.watched, false),
            coalesce(wh.continueWatching, false),
            wh.lastPlayed,
            e.releaseDate,
            e.overview,
            null,
            null,
            null,
            e.season.tvShow.id,
            e.season.tvShow.title,
            e.season.tvShow.thumbnail.id,
            e.season.number,
            e.id,
            e.number,
            e.endNumber,
            e.image.id,
            e.title
        ) from Episode e
            left join WatchHistory wh on e.mediaItem.id = wh.mediaItem.id and wh.user.id = :userId
            where e.season.tvShow.id = :tvShowId and e.season.number != 0
            order by e.season.number, e.number
            limit 1
            """
    )
    fun findFirstInShow(tvShowId: Long, userId: Long): MediaItemWithWatchHistory?

    @Query(
        """select e.mediaItem.id 
        from Episode e
        where e.season.tvShow.id = :tvShowId and (e.season.number, e.number) < (:season, :episode)
        order by e.season.number desc, e.number desc
        limit 1
        """
    )
    fun findPrevEpisodeMediaItemId(tvShowId: Long, season: Int, episode: Int): Long?

    @Modifying
    @Transactional
    @Query("update Episode e set e.image = :image where e.id = :id")
    fun updateImage(id: Long, image: Image?): Int
}
