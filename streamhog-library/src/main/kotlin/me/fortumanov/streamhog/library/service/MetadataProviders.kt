package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.configuration.service.MetadataConfiguration
import me.fortumanov.streamhog.library.domain.EpisodeOrder
import me.fortumanov.streamhog.library.domain.external.ExternalEpisode
import me.fortumanov.streamhog.library.domain.external.ExternalIds
import me.fortumanov.streamhog.library.repository.VideoMetadataProvider
import org.springframework.stereotype.Service

@Service
class MetadataProviders(
    private val providers: List<VideoMetadataProvider>,
    private val metadataConfiguration: MetadataConfiguration,
) {

    fun ordered(): List<VideoMetadataProvider> {
        val order = metadataConfiguration.providerOrder
        return providers.filter { it.isConfigured() }
            .sortedBy { provider -> order.indexOf(provider.name).takeIf { it >= 0 } ?: Int.MAX_VALUE }
    }

    fun findTvEpisodeDetails(
        externalIds: ExternalIds,
        seasonNumber: Int,
        episodeNumbers: IntRange,
        episodeOrder: EpisodeOrder,
    ): ExternalEpisode? {
        val orderedProviders = ordered()
        val episodes = episodeNumbers.mapNotNull { episodeNumber ->
            orderedProviders.firstNotNullOfOrNull { provider ->
                provider.findTvEpisodeDetails(externalIds, seasonNumber, episodeNumber, episodeOrder)
            }?.let { episodeNumber to it }
        }
        return merge(episodes)
    }

    private fun merge(numberedEpisodes: List<Pair<Int, ExternalEpisode>>): ExternalEpisode? {
        val episodes = numberedEpisodes.map { it.second }
        val first = episodes.firstOrNull() ?: return null
        if (episodes.size == 1) {
            return first
        }

        return first.copy(
            title = episodes.map { it.title }.distinct().joinToString(" / "),
            overview = numberedEpisodes
                .mapNotNull { [number, episode] ->
                    episode.overview?.takeIf(String::isNotBlank)?.let {
                        overviewPart(number, episode.title, it)
                    }
                }
                .joinToString("\n\n")
                .ifEmpty { null },
            people = episodes.flatMap { it.people }.distinctBy { it.name.lowercase() to (it.character ?: it.role) },
        )
    }

    private fun overviewPart(number: Int, title: String, overview: String) =
        "Episode $number - $title\n${overview.trim()}"
}
