package me.fortumanov.streamhog.library.domain.external

import me.fortumanov.streamhog.library.domain.ExternalIdType

data class ExternalId(val externalId: String, val type: ExternalIdType)
