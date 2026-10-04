package me.fortumanov.streamhog.library.service

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.library.domain.MediaItemPath
import me.fortumanov.streamhog.library.service.LibraryScannerService.Companion.findMissingMediaItems
import me.fortumanov.streamhog.library.service.LibraryScannerService.Companion.runWithRetry
import org.slf4j.LoggerFactory
import org.springframework.dao.CannotAcquireLockException
import org.springframework.dao.DataIntegrityViolationException
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.absolutePathString
import kotlin.io.path.createDirectories
import kotlin.io.path.createFile

class LibraryScannerServiceTest : FunSpec({

    val logger = LoggerFactory.getLogger(LibraryScannerServiceTest::class.java)

    context("findMissingMediaItems") {

        val tempDir = Files.createTempDirectory("scanner-test")
        val availableRoot = tempDir.resolve("movies").createDirectories()
        val unavailableRoot = tempDir.resolve("offline")
        val removedRoot = tempDir.resolve("removed")

        fun item(id: Long, path: Path) = MediaItemPath(id, path.absolutePathString())

        val found = item(1, availableRoot.resolve("found.mkv").createFile())
        val deleted = item(2, availableRoot.resolve("deleted.mkv"))
        val existsButNotWalked = item(3, availableRoot.resolve("deep.mkv").createFile())
        val offline = item(4, unavailableRoot.resolve("offline.mkv"))
        val outsideRoots = item(5, removedRoot.resolve("removed.mkv"))
        val all = listOf(found, deleted, existsButNotWalked, offline, outsideRoots)

        test("removes deleted files and files outside configured roots, keeps unavailable roots") {
            findMissingMediaItems(
                mediaItems = all,
                configuredRoots = listOf(availableRoot, unavailableRoot),
                availableRoots = listOf(availableRoot),
                foundPaths = setOf(found.path),
                scope = null,
            ) shouldContainExactlyInAnyOrder listOf(deleted, outsideRoots)
        }

        test("keeps everything when no root is available") {
            findMissingMediaItems(
                mediaItems = all.filter { it != outsideRoots },
                configuredRoots = listOf(availableRoot, unavailableRoot),
                availableRoots = emptyList(),
                foundPaths = emptySet(),
                scope = null,
            ) shouldBe emptyList()
        }

        test("only considers items inside the scope") {
            findMissingMediaItems(
                mediaItems = all,
                configuredRoots = listOf(availableRoot, unavailableRoot),
                availableRoots = listOf(availableRoot),
                foundPaths = emptySet(),
                scope = Path.of(deleted.path),
            ) shouldContainExactly listOf(deleted)
        }
    }

    context("runWithRetry") {

        test("retries on constraint violation and lock failure") {
            var attempts = 0
            runWithRetry(
                ScanTask("retry") {
                    attempts++
                    when (attempts) {
                        1 -> throw DataIntegrityViolationException("duplicate genre")
                        2 -> throw RuntimeException(CannotAcquireLockException("lock timeout"))
                    }
                },
                logger,
            )
            attempts shouldBe 3
        }

        test("does not retry other errors and does not rethrow") {
            var attempts = 0
            runWithRetry(ScanTask("fail") { attempts++; error("ffprobe failed") }, logger)
            attempts shouldBe 1
        }

        test("gives up after max attempts") {
            var attempts = 0
            runWithRetry(ScanTask("fail") { attempts++; throw DataIntegrityViolationException("duplicate") }, logger)
            attempts shouldBe 3
        }
    }
})
