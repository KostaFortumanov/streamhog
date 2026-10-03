package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.configuration.service.MetadataConfiguration
import me.fortumanov.streamhog.library.repository.VideoMetadataProvider
import org.springframework.stereotype.Service

@Service
class MetadataProviders(
    private val providers: List<VideoMetadataProvider>,
    private val metadataConfiguration: MetadataConfiguration,
) {

    fun ordered(): List<VideoMetadataProvider> {
        val order = metadataConfiguration.providerOrder
        return providers.sortedBy { provider -> order.indexOf(provider.name).takeIf { it >= 0 } ?: Int.MAX_VALUE }
    }
}
