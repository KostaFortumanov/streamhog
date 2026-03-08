package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.library.domain.ProcessResult
import org.springframework.stereotype.Service

@Service
class ProcessRunner {

    fun run(command: List<String>): ProcessResult {
        val process = ProcessBuilder(command).start()
        return ProcessResult(
            stdout = process.inputStream.bufferedReader().use { it.readText() },
            stderr = process.errorStream.bufferedReader().use { it.readText() },
            exitCode = process.waitFor(),
        )
    }
}
