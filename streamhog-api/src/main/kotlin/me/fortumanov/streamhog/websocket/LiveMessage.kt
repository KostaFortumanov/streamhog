package me.fortumanov.streamhog.websocket

import me.fortumanov.streamhog.library.domain.api.ActivePlaybackResponse
import me.fortumanov.streamhog.library.domain.api.NetworkSampleResponse
import me.fortumanov.streamhog.library.domain.api.SystemSampleResponse

data class LiveMessage(
    val activity: List<ActivePlaybackResponse>? = null,
    val network: NetworkSampleResponse? = null,
    val system: SystemSampleResponse? = null,
)
