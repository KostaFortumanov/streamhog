package me.fortumanov.streamhog.library.domain.playback

data class SegmentPlan(val boundaries: List<Double>) {

    init {
        require(boundaries.size >= 2) { "Segment plan needs at least one segment" }
    }

    val count: Int get() = boundaries.size - 1

    fun start(segment: Int): Double = boundaries[segment]

    fun end(segment: Int): Double = boundaries[segment + 1]

    fun duration(segment: Int): Double = end(segment) - start(segment)

    fun segmentAt(seconds: Double): Int =
        (boundaries.indexOfLast { it <= seconds }).coerceIn(0, count - 1)
}
