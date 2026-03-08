package me.fortumanov.streamhog.library.domain

data class ProcessResult(
    val stdout: String,
    val stderr: String,
    val exitCode: Int,
)
