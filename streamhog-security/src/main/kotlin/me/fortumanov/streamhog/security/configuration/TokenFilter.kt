package me.fortumanov.streamhog.security.configuration

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import me.fortumanov.streamhog.security.repository.StreamhogSessionRepository
import me.fortumanov.streamhog.security.service.TokenService
import me.fortumanov.streamhog.commons.util.authToken
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

@Component
class TokenFilter(
    private val sessionRepository: StreamhogSessionRepository,
    private val tokenService: TokenService,
) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        filterChain: FilterChain,
    ) {
        request.authToken()?.let { token ->
            // TODO update last used on couple of minutes interval
            sessionRepository.findByToken(tokenService.hashSHA256(token))?.user?.let {
                SecurityContextHolder.getContext().authentication = UsernamePasswordAuthenticationToken(
                    it.username,
                    null,
                    listOf(SimpleGrantedAuthority(it.role.name)),
                )
            }
        }

        filterChain.doFilter(request, response)
    }
}
