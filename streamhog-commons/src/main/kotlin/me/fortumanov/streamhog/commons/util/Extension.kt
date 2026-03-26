package me.fortumanov.streamhog.commons.util

import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.HttpHeaders
import org.springframework.web.util.UriBuilder

fun HttpServletRequest.authToken(): String? = getHeader(HttpHeaders.AUTHORIZATION)?.removePrefix("Bearer ")

fun HttpServletRequest.userAgent(): String? = getHeader(HttpHeaders.USER_AGENT)

fun UriBuilder.queryParamIfPresent(name: String, value: Any?) = value?.let {
    queryParam(name, it.toString())
} ?: this

fun <K> Map<K, String>.getIfNotBlank(key: K) = get(key)?.takeIf { it.isNotBlank() }

fun Boolean.alsoIfFalse(block: () -> Unit): Boolean {
    if (!this) {
        block()
    }

    return this
}
