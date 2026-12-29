package me.fortumanov.streamhog.network

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import me.fortumanov.streamhog.commons.util.authToken
import me.fortumanov.streamhog.library.domain.playback.ActivePlaybackKey
import me.fortumanov.streamhog.library.service.NetworkUsageService
import me.fortumanov.streamhog.security.service.SessionService
import org.springframework.http.HttpHeaders
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

@Component
class NetworkUsageFilter(
    private val networkUsageService: NetworkUsageService,
    private val sessionService: SessionService,
) : OncePerRequestFilter() {

    override fun shouldNotFilter(request: HttpServletRequest): Boolean =
        request.getHeader(HttpHeaders.UPGRADE) != null

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        val stream by lazy(LazyThreadSafetyMode.NONE) { findStream(request) }
        filterChain.doFilter(
            request,
            CountingResponse(response) {
                networkUsageService.sent(it.toLong(), stream)
            },
        )
    }

    private fun findStream(request: HttpServletRequest): ActivePlaybackKey? =
        (request.getAttribute(MEDIA_ITEM_ID) as? Long)?.let { mediaItemId ->
            request.authToken()?.let(sessionService::findSessionByToken)?.let { ActivePlaybackKey(it.id, mediaItemId) }
        }

    companion object {

        const val MEDIA_ITEM_ID = "streamhog.streamedMediaItemId"
    }
}
