package me.fortumanov.streamhog.requests

data class WatchProgressRequest(val playbackPositionMillis: Long, val audioId: Long?, val subtitleId: Long?)
