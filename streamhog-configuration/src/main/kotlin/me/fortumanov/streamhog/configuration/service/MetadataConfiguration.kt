package me.fortumanov.streamhog.configuration.service

import me.fortumanov.streamhog.configuration.domain.ConfigKeys
import org.springframework.stereotype.Component

@Component
class MetadataConfiguration internal constructor(private val config: ConfigurationProvider) {

    private val keys = ConfigKeys.Metadata

    val tmdbReadAccessToken: String
        get() = config.getString(keys.TMDB_READ_ACCESS_TOKEN)

    val omdbApiKey: String
        get() = config.getString(keys.OMDB_API_KEY)

    val providerOrder: List<String>
        get() = config.getList(keys.PROVIDER_ORDER)

    val combineOmdbRatings: Boolean
        get() = config.getBoolean(keys.COMBINE_OMDB_RATINGS)
}
