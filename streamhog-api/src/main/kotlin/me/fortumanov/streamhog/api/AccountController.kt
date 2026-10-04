package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import me.fortumanov.streamhog.commons.util.authToken
import me.fortumanov.streamhog.requests.ChangePasswordRequest
import me.fortumanov.streamhog.security.service.StreamhogUserService
import me.fortumanov.streamhog.security.service.UserManagementService
import org.springframework.http.HttpStatus
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*

@RestController
@Tag(name = "account")
@RequestMapping("/api/account")
class AccountController(
    private val userService: StreamhogUserService,
    private val userManagementService: UserManagementService,
) {

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun changePassword(
        @RequestBody passwordRequest: ChangePasswordRequest,
        request: HttpServletRequest,
        authentication: Authentication,
    ) {
        val user = userService.findByUsername(authentication.name)
            ?: throw IllegalStateException("No authenticated user")
        val token = request.authToken() ?: throw IllegalStateException("No auth token")
        userManagementService.changePassword(user, passwordRequest.currentPassword, passwordRequest.newPassword, token)
    }
}
