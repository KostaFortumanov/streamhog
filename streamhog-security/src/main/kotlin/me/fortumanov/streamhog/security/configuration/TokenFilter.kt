package me.fortumanov.streamhog.security.configuration

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import me.fortumanov.streamhog.commons.util.authToken
import me.fortumanov.streamhog.security.service.SessionService
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

@Component
class TokenFilter(private val sessionService: SessionService) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        request.authToken()?.let { token ->
            sessionService.findSessionByToken(token)?.let { session ->
                sessionService.touchSession(session)
                SecurityContextHolder.getContext().authentication = UsernamePasswordAuthenticationToken(
                    session.user.username,
                    null,
                    (session.user.effectivePermissions + session.user.role)
                        .map { SimpleGrantedAuthority(it.name) },
                )
            }
        }

        filterChain.doFilter(request, response)
    }
}
