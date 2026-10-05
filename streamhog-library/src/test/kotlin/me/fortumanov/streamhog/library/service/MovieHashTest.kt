package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import kotlin.io.path.writeBytes

class MovieHashTest : FunSpec({

    val tempDir = Files.createTempDirectory("movie-hash-test")

    test("hash of zero filled file is its size") {
        val file = tempDir.resolve("zeros.mkv").apply { writeBytes(ByteArray(200_000)) }

        MovieHash.compute(file) shouldBe "%016x".format(200_000L)
    }

    test("adds little endian words of the first and last 64 KiB") {
        val chunk = 64 * 1024
        val size = 3 * chunk
        val bytes = ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN)
            .putLong(0, 1L)
            .putLong(8, 0x0102030405060708L)
            .putLong(chunk + 8, 999L)
            .putLong(size - 8, -1L)
            .array()
        val file = tempDir.resolve("pattern.mkv").apply { writeBytes(bytes) }

        val expected = size.toLong() + 1L + 0x0102030405060708L - 1L
        MovieHash.compute(file) shouldBe "%016x".format(expected)
    }

    test("matches the OpenSubtitles reference implementation") {
        val bytes = ByteArray(200_003) { ((it * 31 + 7) % 251).toByte() }
        val file = tempDir.resolve("reference.mkv").apply { writeBytes(bytes) }

        MovieHash.compute(file) shouldBe "0f83f960fe71cb37"
    }

    test("files smaller than 64 KiB have no hash") {
        val file = tempDir.resolve("small.mkv").apply { writeBytes(ByteArray(1000)) }

        MovieHash.compute(file) shouldBe null
    }
})
