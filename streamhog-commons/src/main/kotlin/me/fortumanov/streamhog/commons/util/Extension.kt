package me.fortumanov.streamhog.commons.util

import jakarta.servlet.http.Cookie
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpHeaders
import org.springframework.web.util.UriBuilder
import java.nio.file.attribute.FileTime
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId

fun HttpServletRequest.authToken(): String? =
    cookies?.firstOrNull { it.name == "AUTH_TOKEN" }?.value
        ?: getHeader(HttpHeaders.AUTHORIZATION)?.removePrefix("Bearer ")

fun HttpServletRequest.userAgent(): String? = getHeader(HttpHeaders.USER_AGENT)

fun HttpServletResponse.addAuthCookie(token: String, secure: Boolean) =
    addCookie(Cookie("AUTH_TOKEN", token).apply {
        isHttpOnly = true
        this.secure = secure
        path = "/"
        maxAge = Duration.ofDays(9999).seconds.toInt()
    })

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

fun FileTime.toLocalDateTime(): LocalDateTime = LocalDateTime.ofInstant(this.toInstant(), ZoneId.systemDefault())

fun <T, R> Pair<List<T>, List<T>>.map(transform: (T) -> R): Pair<List<R>, List<R>> =
    this.first.map(transform) to this.second.map(transform)
