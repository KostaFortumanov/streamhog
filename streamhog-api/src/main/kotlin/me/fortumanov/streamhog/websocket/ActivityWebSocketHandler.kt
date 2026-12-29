package me.fortumanov.streamhog.websocket

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.event.NetworkSampledEvent
import me.fortumanov.streamhog.library.event.PlaybackActivityChangedEvent
import me.fortumanov.streamhog.library.event.SystemSampledEvent
import me.fortumanov.streamhog.library.service.ActivityService
import me.fortumanov.streamhog.library.service.TranscodeSessionService
import me.fortumanov.streamhog.security.domain.UserRole
import me.fortumanov.streamhog.security.service.SessionService
import org.springframework.context.event.EventListener
import org.springframework.scheduling.annotation.Async
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.web.socket.CloseStatus
import org.springframework.web.socket.PingMessage
import org.springframework.web.socket.TextMessage
import org.springframework.web.socket.WebSocketMessage
import org.springframework.web.socket.WebSocketSession
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator
import org.springframework.web.socket.handler.TextWebSocketHandler
import tools.jackson.databind.ObjectMapper
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

@Component
class ActivityWebSocketHandler(
    private val activityService: ActivityService,
    private val transcodeSessionService: TranscodeSessionService,
    private val sessionService: SessionService,
    private val objectMapper: ObjectMapper,
) : TextWebSocketHandler() {

    private val log = loggerFor<ActivityWebSocketHandler>()
    private val sendTimeLimitMillis = 5_000
    private val sendBufferLimitBytes = 512 * 1024

    private val connections = ConcurrentHashMap<String, WebSocketSession>()

    // keeps an older list from being sent after a newer one
    private val sendLock = ReentrantLock()

    override fun afterConnectionEstablished(session: WebSocketSession) {
        val connection = ConcurrentWebSocketSessionDecorator(session, sendTimeLimitMillis, sendBufferLimitBytes)
        sendLock.withLock {
            connections[session.id] = connection
            send(connection, activityMessage())
        }
    }

    override fun afterConnectionClosed(session: WebSocketSession, status: CloseStatus) {
        connections.remove(session.id)
    }

    @Async
    @EventListener(PlaybackActivityChangedEvent::class)
    fun broadcast() {
        if (connections.isEmpty()) {
            return
        }
        sendLock.withLock {
            val message = activityMessage()
            connections.values.forEach { send(it, message) }
        }
    }

    @Async
    @EventListener
    fun broadcastNetworkSample(event: NetworkSampledEvent) = broadcastSample(LiveMessage(network = event.sample))

    @Async
    @EventListener
    fun broadcastSystemSample(event: SystemSampledEvent) = broadcastSample(LiveMessage(system = event.sample))

    @Scheduled(fixedDelay = 5_000)
    fun broadcastTranscodeProgress() {
        if (connections.isNotEmpty() && transcodeSessionService.hasRunningJobs()) {
            broadcast()
        }
    }

    /** Keeps proxies from closing idle connections and disconnects users who logged out or are no longer admins. */
    @Scheduled(fixedDelay = 30_000)
    fun checkConnections() {
        connections.values.forEach { connection ->
            if (isAdmin(connection)) {
                send(connection, PingMessage())
            } else {
                close(connection, CloseStatus.POLICY_VIOLATION)
            }
        }
    }

    private fun isAdmin(connection: WebSocketSession): Boolean {
        val token = connection.attributes[SessionHandshakeInterceptor.TOKEN_ATTRIBUTE] as String
        return sessionService.findSessionByToken(token)?.user?.role == UserRole.ADMIN
    }

    private fun broadcastSample(sample: LiveMessage) {
        if (connections.isEmpty()) {
            return
        }
        val message = message(sample)
        connections.values.forEach { send(it, message) }
    }

    private fun activityMessage() = message(LiveMessage(activity = activityService.findActive()))

    private fun message(message: LiveMessage) = TextMessage(objectMapper.writeValueAsString(message))

    private fun send(connection: WebSocketSession, message: WebSocketMessage<*>) {
        try {
            connection.sendMessage(message)
        } catch (e: Exception) {
            log.debug("Dropping websocket connection [{}]", connection.id, e)
            close(connection, CloseStatus.SESSION_NOT_RELIABLE)
        }
    }

    private fun close(connection: WebSocketSession, status: CloseStatus) {
        connections.remove(connection.id)
        try {
            connection.close(status)
        } catch (e: Exception) {
            log.debug("Closing websocket connection [{}] failed", connection.id, e)
        }
    }
}
