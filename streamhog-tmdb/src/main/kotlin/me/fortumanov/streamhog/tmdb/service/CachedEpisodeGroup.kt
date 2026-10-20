package me.fortumanov.streamhog.tmdb.service

import me.fortumanov.streamhog.tmdb.domain.TmdbEpisodeGroupDetails
import java.time.Instant

data class CachedEpisodeGroup(val group: TmdbEpisodeGroupDetails?, val fetchedAt: Instant)
