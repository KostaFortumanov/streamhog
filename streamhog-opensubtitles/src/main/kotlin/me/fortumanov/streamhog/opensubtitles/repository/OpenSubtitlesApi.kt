package me.fortumanov.streamhog.opensubtitles.repository

import me.fortumanov.streamhog.commons.config.RequestInterceptor
import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.configuration.service.OpenSubtitlesConfiguration
import me.fortumanov.streamhog.opensubtitles.domain.OpenSubtitlesDownloadResponse
import me.fortumanov.streamhog.opensubtitles.domain.OpenSubtitlesLoginResponse
import me.fortumanov.streamhog.opensubtitles.domain.OpenSubtitlesSearchResponse
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.stereotype.Repository
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.RestClient
import org.springframework.web.client.body
import org.springframework.web.util.UriComponentsBuilder
import java.net.URI
import java.time.Duration
import java.time.Instant

@Repository
class OpenSubtitlesApi(private val configuration: OpenSubtitlesConfiguration) {

    private val logger = loggerFor<OpenSubtitlesApi>()

    private val api = RestClient.builder()
        .requestInterceptor(RequestInterceptor())
        .defaultHeader(HttpHeaders.USER_AGENT, USER_AGENT)
        .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
        .requestInterceptor { request, body, execution ->
            if (!request.headers.containsHeader(API_KEY_HEADER)) {
                request.headers.set(API_KEY_HEADER, configuration.apiKey)
            }
            execution.execute(request, body)
        }
        .build()

    @Volatile
    private var session: Session? = null

    val isConfigured: Boolean
        get() = configuration.apiKey.isNotBlank()

    fun search(params: Map<String, String>): OpenSubtitlesSearchResponse? = withReadableErrors {
        val uri = UriComponentsBuilder.fromUriString("$BASE_URL/subtitles")
            .apply { params.toSortedMap().forEach { queryParam(it.key, it.value) } }
            .encode()
            .build()
            .toUri()

        api.get()
            .uri(uri)
            .retrieve()
            .body<OpenSubtitlesSearchResponse>()
    }

    fun download(fileId: Long): Pair<OpenSubtitlesDownloadResponse, ByteArray>? {
        val response = withReadableErrors {
            withSession { session ->
                api.post()
                    .uri("https://${session?.host ?: DEFAULT_HOST}/api/v1/download")
                    .headers { headers -> session?.let { headers.setBearerAuth(it.token) } }
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(mapOf("file_id" to fileId))
                    .retrieve()
                    .body<OpenSubtitlesDownloadResponse>()
            }
        } ?: return null

        logger.info("Downloading OpenSubtitles file [{}], [{}] downloads remaining", fileId, response.remaining)
        val content = RestClient.create()
            .get()
            .uri(URI.create(response.link))
            .header(HttpHeaders.USER_AGENT, USER_AGENT)
            .retrieve()
            .body<ByteArray>()
            ?: return null

        return response to content
    }

    private fun <T> withReadableErrors(block: () -> T): T = try {
        block()
    } catch (e: HttpClientErrorException) {
        val message = runCatching { e.getResponseBodyAs(Map::class.java)?.get("message") as? String }.getOrNull()
        throw IllegalStateException(message ?: e.message, e)
    }

    private fun <T> withSession(block: (Session?) -> T): T {
        if (configuration.username.isBlank()) {
            return block(null)
        }

        return try {
            block(currentSession())
        } catch (_: HttpClientErrorException.Unauthorized) {
            session = null
            block(currentSession())
        }
    }

    @Synchronized
    private fun currentSession(): Session {
        session?.takeIf { it.expiresAt.isAfter(Instant.now()) }?.let { return it }

        val response = api.post()
            .uri("$BASE_URL/login")
            .contentType(MediaType.APPLICATION_JSON)
            .body(mapOf("username" to configuration.username, "password" to configuration.password))
            .retrieve()
            .body<OpenSubtitlesLoginResponse>()
            ?: throw IllegalStateException("Empty OpenSubtitles login response")

        return Session(
            token = response.token,
            host = response.baseUrl?.removePrefix("https://")?.substringBefore('/') ?: DEFAULT_HOST,
            expiresAt = Instant.now().plus(TOKEN_LIFETIME),
        ).also { session = it }
    }

    private data class Session(val token: String, val host: String, val expiresAt: Instant)

    companion object {

        private const val DEFAULT_HOST = "api.opensubtitles.com"
        private const val BASE_URL = "https://$DEFAULT_HOST/api/v1"
        private const val API_KEY_HEADER = "Api-Key"
        private const val USER_AGENT = "StreamHog v0.0.1"
        private val TOKEN_LIFETIME = Duration.ofHours(23)
    }
}
