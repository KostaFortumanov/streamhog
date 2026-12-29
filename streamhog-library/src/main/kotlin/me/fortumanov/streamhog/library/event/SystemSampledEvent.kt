package me.fortumanov.streamhog.library.event

import me.fortumanov.streamhog.library.domain.api.SystemSampleResponse

data class SystemSampledEvent(val sample: SystemSampleResponse)
