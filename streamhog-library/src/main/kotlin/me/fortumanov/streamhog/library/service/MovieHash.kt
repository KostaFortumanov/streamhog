package me.fortumanov.streamhog.library.service

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.nio.file.Path
import java.nio.file.StandardOpenOption

/**
 * OpenSubtitles hash: file size plus the sums of the first and last 64 KiB as little endian 64 bit words,
 * see https://opensubtitles.stoplight.io/docs/opensubtitles-api/4wccbf76rim38-hash-source-codes
 */
object MovieHash {

    private const val CHUNK_SIZE = 64 * 1024

    fun compute(path: Path): String? = FileChannel.open(path, StandardOpenOption.READ).use { channel ->
        val size = channel.size()
        if (size < CHUNK_SIZE) {
            return null
        }

        val hash = size + chunkSum(channel, 0) + chunkSum(channel, size - CHUNK_SIZE)
        "%016x".format(hash)
    }

    private fun chunkSum(channel: FileChannel, position: Long): Long {
        val buffer = ByteBuffer.allocate(CHUNK_SIZE).order(ByteOrder.LITTLE_ENDIAN)
        while (buffer.hasRemaining()) {
            if (channel.read(buffer, position + buffer.position()) < 0) {
                break
            }
        }
        buffer.flip()

        val longs = buffer.asLongBuffer()
        var sum = 0L
        while (longs.hasRemaining()) {
            sum += longs.get()
        }
        return sum
    }
}
