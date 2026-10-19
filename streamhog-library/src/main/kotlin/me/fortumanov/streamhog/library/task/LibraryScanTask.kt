package me.fortumanov.streamhog.library.task

import me.fortumanov.streamhog.library.domain.TaskOccurrence
import me.fortumanov.streamhog.library.domain.TaskSchedule
import me.fortumanov.streamhog.library.service.LibraryScannerService
import me.fortumanov.streamhog.library.service.LibraryService
import org.springframework.stereotype.Component

@Component
class LibraryScanTask(
    private val libraryService: LibraryService,
    private val libraryScannerService: LibraryScannerService,
) : ScheduledTask {

    override val key = "library_scan"
    override val name = "Library scan"
    override val description = """
        Scans all libraries for new, changed and removed files
    """.trimIndent()
    override val order = 1
    override val defaultEnabled = true
    override val defaultSchedule = TaskSchedule(TaskOccurrence.INTERVAL, intervalMinutes = 120)

    override fun run(progress: TaskProgress) {
        val libraries = libraryService.findAllLibraries()
        progress.total = libraries.size
        libraries.forEach { library ->
            libraryScannerService.scanLibrary(library)
            progress.current++
        }
    }
}
