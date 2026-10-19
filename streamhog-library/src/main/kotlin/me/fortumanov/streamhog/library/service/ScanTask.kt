package me.fortumanov.streamhog.library.service

internal class ScanTask<out T>(val description: String, val block: () -> T)
