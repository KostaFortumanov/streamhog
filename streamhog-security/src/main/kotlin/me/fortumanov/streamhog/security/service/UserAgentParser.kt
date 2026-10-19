package me.fortumanov.streamhog.security.service

import org.springframework.stereotype.Service
import ua_parser.Parser

@Service
class UserAgentParser {

    private val parser = Parser()

    fun deviceName(userAgent: String?): String {
        if (userAgent.isNullOrBlank()) {
            return UNKNOWN_DEVICE
        }

        val client = parser.parse(userAgent)
        val browser = client.userAgent.family.takeIf { it != OTHER }
            ?: userAgent.substringBefore("/").substringBefore(" ").takeIf { it.isNotBlank() }
        val platform = client.os.family.takeIf { it != OTHER }

        return when {
            browser != null && platform != null -> "$browser on $platform"
            else -> browser ?: platform ?: UNKNOWN_DEVICE
        }
    }

    companion object {

        private const val OTHER = "Other"
        private const val UNKNOWN_DEVICE = "Unknown device"
    }
}
