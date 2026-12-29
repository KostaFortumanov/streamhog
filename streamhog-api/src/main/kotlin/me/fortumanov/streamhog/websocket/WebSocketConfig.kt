package me.fortumanov.streamhog.websocket

import org.springframework.context.annotation.Configuration
import org.springframework.web.socket.config.annotation.EnableWebSocket
import org.springframework.web.socket.config.annotation.WebSocketConfigurer
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry

@Configuration
@EnableWebSocket
class WebSocketConfig(
    private val activityHandler: ActivityWebSocketHandler,
    private val handshakeInterceptor: SessionHandshakeInterceptor,
) : WebSocketConfigurer {

    override fun registerWebSocketHandlers(registry: WebSocketHandlerRegistry) {
        registry.addHandler(activityHandler, "/api/admin/dashboard/activity/live")
            .addInterceptors(handshakeInterceptor)
            // SessionHandshakeInterceptor checks the origin
            .setAllowedOriginPatterns("*")
    }
}
