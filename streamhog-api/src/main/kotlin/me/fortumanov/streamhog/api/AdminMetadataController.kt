package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import me.fortumanov.streamhog.configuration.service.MetadataConfiguration
import me.fortumanov.streamhog.configuration.service.SettingsService
import me.fortumanov.streamhog.omdb.repository.OmdbApi
import me.fortumanov.streamhog.requests.MetadataValidationRequest
import me.fortumanov.streamhog.responses.KeyStatus
import me.fortumanov.streamhog.responses.MetadataValidationResponse
import me.fortumanov.streamhog.tmdb.repository.TmdbApi
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@Tag(name = "admin-metadata")
@RequestMapping("/api/admin/metadata")
class AdminMetadataController(
    private val metadataConfiguration: MetadataConfiguration,
    private val tmdbApi: TmdbApi,
    private val omdbApi: OmdbApi,
) {

    @PostMapping("/validate")
    fun validateKeys(@RequestBody request: MetadataValidationRequest): MetadataValidationResponse =
        MetadataValidationResponse(
            tmdb = keyStatus(
                resolve(request.tmdbReadAccessToken, metadataConfiguration.tmdbReadAccessToken),
                tmdbApi::validateToken,
            ),
            omdb = keyStatus(
                resolve(request.omdbApiKey, metadataConfiguration.omdbApiKey),
                omdbApi::validateKey,
            ),
        )

    private fun resolve(value: String?, stored: String): String =
        if (value == SettingsService.MASK) stored else value?.trim().orEmpty()

    private fun keyStatus(key: String, validate: (String) -> Boolean): KeyStatus = when {
        key.isEmpty() -> KeyStatus.NOT_SET
        validate(key) -> KeyStatus.VALID
        else -> KeyStatus.INVALID
    }
}
