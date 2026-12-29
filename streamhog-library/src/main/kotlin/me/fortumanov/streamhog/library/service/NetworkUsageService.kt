package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.api.NetworkSampleResponse
import me.fortumanov.streamhog.library.domain.api.NetworkUsageResponse
import me.fortumanov.streamhog.library.domain.api.StreamNetworkSampleResponse
import me.fortumanov.streamhog.library.domain.playback.ActivePlaybackKey
import me.fortumanov.streamhog.library.event.NetworkSampledEvent
import org.springframework.context.ApplicationEventPublisher
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.LongAdder

@Service
class NetworkUsageService(private val eventPublisher: ApplicationEventPublisher) {

    private val nanosPerSecond = 1_000_000_000.0
    private val history = Duration.ofMinutes(10)

    private val totalBytes = LongAdder()
    private val streamBytes = ConcurrentHashMap<ActivePlaybackKey, Long>()

    private val samples = ArrayDeque<NetworkSampleResponse>()
    private var lastSampleNanos = System.nanoTime()

    fun sent(bytes: Long, stream: ActivePlaybackKey?) {
        totalBytes.add(bytes)
        stream?.let { streamBytes.merge(it, bytes, Long::plus) }
    }

    fun findUsage(): NetworkUsageResponse = synchronized(samples) {
        NetworkUsageResponse(historyMillis = history.toMillis(), samples = samples.toList())
    }

    @Scheduled(fixedRate = 5_000)
    fun sample() = sample(System.currentTimeMillis(), System.nanoTime())

    fun sample(timeMillis: Long, nanos: Long) {
        val sample = synchronized(samples) {
            val elapsedNanos = nanos - lastSampleNanos
            if (elapsedNanos <= 0) {
                return
            }
            lastSampleNanos = nanos

            NetworkSampleResponse(
                timeMillis = timeMillis,
                bitsPerSecond = bitsPerSecond(totalBytes.sumThenReset(), elapsedNanos),
                streams = streamBytes.keys.toList().mapNotNull { key ->
                    streamBytes.remove(key)?.let { StreamNetworkSampleResponse(key.id, bitsPerSecond(it, elapsedNanos)) }
                },
            ).also {
                samples.addLast(it)
                while (samples.first().timeMillis < timeMillis - history.toMillis()) {
                    samples.removeFirst()
                }
            }
        }
        eventPublisher.publishEvent(NetworkSampledEvent(sample))
    }

    private fun bitsPerSecond(bytes: Long, elapsedNanos: Long): Long =
        (bytes * Byte.SIZE_BITS * nanosPerSecond / elapsedNanos).toLong()
}
