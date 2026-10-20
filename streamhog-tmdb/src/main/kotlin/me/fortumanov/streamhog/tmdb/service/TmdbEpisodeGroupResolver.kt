package me.fortumanov.streamhog.tmdb.service

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.EpisodeOrder
import me.fortumanov.streamhog.tmdb.domain.TmdbEpisodeGroup
import me.fortumanov.streamhog.tmdb.domain.TmdbEpisodeGroupDetails
import me.fortumanov.streamhog.tmdb.domain.TmdbEpisodeGroupEpisode
import me.fortumanov.streamhog.tmdb.domain.TmdbEpisodeGroupSummary
import me.fortumanov.streamhog.tmdb.repository.TmdbApi
import org.springframework.stereotype.Service
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

@Service
class TmdbEpisodeGroupResolver(private val tmdbApi: TmdbApi) {

    private val logger = loggerFor<TmdbEpisodeGroupResolver>()

    private val cache = ConcurrentHashMap<String, CachedEpisodeGroup>()

    fun episodeOrders(groups: List<TmdbEpisodeGroupSummary>): List<EpisodeOrder> =
        groups.mapNotNull { episodeOrder(it.type) }.filter { it != EpisodeOrder.AIRED }.distinct().sorted()

    fun resolveSeason(tmdbId: String, order: EpisodeOrder, seasonNumber: Int): TmdbEpisodeGroup? =
        findGroup(tmdbId, order)?.groups?.find { it.order == seasonNumber }.also {
            if (it == null) {
                logger.warn("No [{}] season [{}] in tmdb episode groups of [{}]", order, seasonNumber, tmdbId)
            }
        }

    fun resolveEpisode(
        tmdbId: String,
        order: EpisodeOrder,
        seasonNumber: Int,
        episodeNumber: Int,
    ): TmdbEpisodeGroupEpisode? = resolveSeason(tmdbId, order, seasonNumber)
        ?.episodes
        ?.sortedBy { it.order }
        ?.getOrNull(episodeNumber - 1)
        .also {
            if (it == null) {
                logger.warn(
                    "No [{}] episode S{}E{} in tmdb episode groups of [{}]",
                    order,
                    seasonNumber,
                    episodeNumber,
                    tmdbId,
                )
            }
        }

    private fun findGroup(tmdbId: String, order: EpisodeOrder): TmdbEpisodeGroupDetails? {
        val key = "$tmdbId:$order"
        val cached = cache[key]?.takeIf { Duration.between(it.fetchedAt, Instant.now()) < CACHE_DURATION }
        if (cached != null) {
            return cached.group
        }

        val group = tmdbApi.findTvShowEpisodeGroups(tmdbId)?.results
            ?.firstOrNull { episodeOrder(it.type) == order }
            ?.let { tmdbApi.findEpisodeGroup(it.id) }
        cache[key] = CachedEpisodeGroup(group, Instant.now())
        return group
    }

    companion object {

        private val CACHE_DURATION = Duration.ofMinutes(15)

        fun episodeOrder(type: Int): EpisodeOrder? = when (type) {
            1 -> EpisodeOrder.AIRED
            2 -> EpisodeOrder.ABSOLUTE
            3 -> EpisodeOrder.DVD
            4 -> EpisodeOrder.DIGITAL
            5 -> EpisodeOrder.STORY_ARC
            6 -> EpisodeOrder.PRODUCTION
            7 -> EpisodeOrder.TV
            else -> null
        }
    }
}
