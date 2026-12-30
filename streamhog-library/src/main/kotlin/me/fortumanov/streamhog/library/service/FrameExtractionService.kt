package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.MediaItem
import org.springframework.stereotype.Service
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.Semaphore
import kotlin.io.path.deleteIfExists
import kotlin.io.path.readBytes

@Service
class FrameExtractionService(private val ffMpegService: FfMpegService) {

    private val maxConcurrentExtractions = 2
    private val permits = Semaphore(maxConcurrentExtractions)

    fun extractFrame(mediaItem: MediaItem): ByteArray? {
        permits.acquire()
        try {
            val destination = Files.createTempFile("streamhog-frame-", null)
            try {
                val positionDivisor = 10
                val extracted = ffMpegService.extractFrame(
                    mediaPath = Path.of(mediaItem.path),
                    positionMillis = mediaItem.durationMillis / positionDivisor,
                    destination = destination,
                )
                return if (extracted) destination.readBytes() else null
            } finally {
                destination.deleteIfExists()
            }
        } finally {
            permits.release()
        }
    }
}
