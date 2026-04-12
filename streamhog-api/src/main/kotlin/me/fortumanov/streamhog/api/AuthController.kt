package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import me.fortumanov.streamhog.commons.util.authToken
import me.fortumanov.streamhog.commons.util.userAgent
import me.fortumanov.streamhog.requests.LoginRequest
import me.fortumanov.streamhog.responses.AuthenticationResponse
import me.fortumanov.streamhog.responses.TokenResponse
import me.fortumanov.streamhog.security.service.SessionService
import me.fortumanov.streamhog.security.service.StreamhogUserService
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.*

@Tag(name = "auth")
@RestController
@RequestMapping("/api")
class AuthController(
    val userService: StreamhogUserService,
    val sessionService: SessionService,
    val authenticationManager: AuthenticationManager,
) {

    @GetMapping("/authenticated")
    fun authenticated(authentication: Authentication): AuthenticationResponse {
        val user = userService.findByUsername(authentication.name)
            ?: throw IllegalStateException("No authentication")
        return AuthenticationResponse(
            id = user.id,
            username = user.username,
            role = user.role,
        )
    }

    @PostMapping("/login")
    fun login(@RequestBody loginRequest: LoginRequest, request: HttpServletRequest): TokenResponse =
        with(loginRequest) {
            val authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken(username, password),
            )
            SecurityContextHolder.getContext().authentication = authentication

            val user = userService.findByUsername(authentication.name)!!
            // TODO parse user agent
            TokenResponse(sessionService.createSession(user, request.userAgent()))
        }

    @PostMapping("/logout")
    fun logout(request: HttpServletRequest, authentication: Authentication) {
        request.authToken()?.let { authToken ->
            sessionService.revokeSession(authentication.name, authToken)
        }
    }
}
