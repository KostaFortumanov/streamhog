package me.fortumanov.streamhog.library.event

import me.fortumanov.streamhog.library.domain.api.NetworkSampleResponse

data class NetworkSampledEvent(val sample: NetworkSampleResponse)
