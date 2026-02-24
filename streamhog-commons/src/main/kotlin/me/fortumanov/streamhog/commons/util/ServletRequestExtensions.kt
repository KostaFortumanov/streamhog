package me.fortumanov.streamhog.commons.util

import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.HttpHeaders

fun HttpServletRequest.authToken(): String? = getHeader(HttpHeaders.AUTHORIZATION)?.removePrefix("Bearer ")

fun HttpServletRequest.userAgent(): String? = getHeader(HttpHeaders.USER_AGENT)
