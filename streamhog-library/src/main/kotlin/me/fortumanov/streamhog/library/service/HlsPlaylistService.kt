package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.configuration.service.TranscodingConfiguration
import me.fortumanov.streamhog.library.domain.playback.SegmentPlan
import org.springframework.stereotype.Service
import java.util.*
import kotlin.math.ceil

@Service
class HlsPlaylistService(private val transcodingConfiguration: TranscodingConfiguration) {

    fun fixedSegments(durationMillis: Long): SegmentPlan {
        val duration = durationMillis / 1000.0
        val length = transcodingConfiguration.segmentLengthSeconds
        val starts = generateSequence(0.0) { it + length }.takeWhile { it < duration }.toList()
        return SegmentPlan(mergeShortTail(starts + duration))
    }

    fun keyframeSegments(keyframes: List<Double>, durationMillis: Long): SegmentPlan {
        val duration = durationMillis / 1000.0
        val length = transcodingConfiguration.segmentLengthSeconds
        val boundaries = mutableListOf(0.0)
        keyframes.filter { it < duration }.forEach { keyframe ->
            if (keyframe - boundaries.last() >= length) {
                boundaries += keyframe
            }
        }
        return SegmentPlan(mergeShortTail(boundaries + duration))
    }

    fun playlist(plan: SegmentPlan): String = buildString {
        appendLine("#EXTM3U")
        appendLine("#EXT-X-VERSION:3")
        appendLine("#EXT-X-TARGETDURATION:${ceil((0 until plan.count).maxOf(plan::duration)).toInt()}")
        appendLine("#EXT-X-MEDIA-SEQUENCE:0")
        appendLine("#EXT-X-PLAYLIST-TYPE:VOD")
        for (segment in 0 until plan.count) {
            appendLine("#EXTINF:${String.format(Locale.ROOT, "%.6f", plan.duration(segment))},")
            appendLine("$segment.ts")
        }
        appendLine("#EXT-X-ENDLIST")
    }

    private fun mergeShortTail(boundaries: List<Double>): List<Double> =
        if (boundaries.size > 2 && boundaries[boundaries.size - 1] - boundaries[boundaries.size - 2] < MIN_TAIL_SECONDS) {
            boundaries.dropLast(2) + boundaries.last()
        } else {
            boundaries
        }

    companion object {

        private const val MIN_TAIL_SECONDS = 1.0
    }
}
