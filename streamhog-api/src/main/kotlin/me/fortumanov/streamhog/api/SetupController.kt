package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import me.fortumanov.streamhog.commons.util.addAuthCookie
import me.fortumanov.streamhog.commons.util.userAgent
import me.fortumanov.streamhog.configuration.service.SecurityConfiguration
import me.fortumanov.streamhog.configuration.service.SetupConfiguration
import me.fortumanov.streamhog.library.domain.RefreshOptions
import me.fortumanov.streamhog.library.service.LibraryRefreshService
import me.fortumanov.streamhog.library.service.LibraryService
import me.fortumanov.streamhog.requests.SetupAdminRequest
import me.fortumanov.streamhog.responses.SetupStatus
import me.fortumanov.streamhog.responses.SetupStatusResponse
import me.fortumanov.streamhog.responses.TokenResponse
import me.fortumanov.streamhog.security.service.SessionService
import me.fortumanov.streamhog.security.service.UserManagementService
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

@RestController
@Tag(name = "setup")
@RequestMapping("/api")
class SetupController(
    private val userManagementService: UserManagementService,
    private val sessionService: SessionService,
    private val setupConfiguration: SetupConfiguration,
    private val securityConfiguration: SecurityConfiguration,
    private val libraryService: LibraryService,
    private val libraryRefreshService: LibraryRefreshService,
) {

    @GetMapping("/setup/status")
    fun setupStatus(): SetupStatusResponse = SetupStatusResponse(
        when {
            !userManagementService.hasUsers() -> SetupStatus.ADMIN_REQUIRED
            setupConfiguration.inProgress -> SetupStatus.IN_PROGRESS
            else -> SetupStatus.COMPLETE
        },
    )

    @PostMapping("/setup/admin")
    fun createAdmin(
        @RequestBody request: SetupAdminRequest,
        httpRequest: HttpServletRequest,
        response: HttpServletResponse,
    ): TokenResponse {
        val user = userManagementService.createInitialAdmin(request.username, request.password)
        setupConfiguration.markInProgress()

        val token = sessionService.createSession(user, httpRequest.userAgent())
        response.addAuthCookie(token, securityConfiguration.secureAuthCookie)
        return TokenResponse(token)
    }

    @PostMapping("/admin/setup/complete")
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun completeSetup() {
        setupConfiguration.markComplete()
        libraryService.findAllLibraries().forEach { library ->
            libraryRefreshService.refreshLibrary(
                library,
                RefreshOptions(replaceMetadata = false, replaceImages = false)
            )
        }
    }
}
