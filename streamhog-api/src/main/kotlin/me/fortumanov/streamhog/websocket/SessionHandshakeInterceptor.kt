package me.fortumanov.streamhog.websocket

import me.fortumanov.streamhog.commons.util.authToken
import org.springframework.http.HttpStatus
import org.springframework.http.server.ServerHttpRequest
import org.springframework.http.server.ServerHttpResponse
import org.springframework.http.server.ServletServerHttpRequest
import org.springframework.stereotype.Component
import org.springframework.web.socket.WebSocketHandler
import org.springframework.web.socket.server.HandshakeInterceptor
import java.net.URI

@Component
class SessionHandshakeInterceptor : HandshakeInterceptor {

    override fun beforeHandshake(
        request: ServerHttpRequest,
        response: ServerHttpResponse,
        wsHandler: WebSocketHandler,
        attributes: MutableMap<String, Any>,
    ): Boolean {
        val servletRequest = (request as ServletServerHttpRequest).servletRequest
        val token = servletRequest.authToken()
        if (token == null || !isSameHost(request.headers.origin, servletRequest.serverName)) {
            response.setStatusCode(HttpStatus.FORBIDDEN)
            return false
        }
        attributes[TOKEN_ATTRIBUTE] = token
        return true
    }

    override fun afterHandshake(
        request: ServerHttpRequest,
        response: ServerHttpResponse,
        wsHandler: WebSocketHandler,
        exception: Exception?,
    ) = Unit

    /**
     * Browsers send the auth cookie with websocket requests from any site, so other sites have to be rejected here.
     * Ports are ignored because reverse proxies often drop them from the Host header.
     */
    private fun isSameHost(origin: String?, serverName: String): Boolean =
        origin == null || runCatching { URI(origin).host }.getOrNull().equals(serverName, ignoreCase = true)

    companion object {

        const val TOKEN_ATTRIBUTE = "token"
    }
}
