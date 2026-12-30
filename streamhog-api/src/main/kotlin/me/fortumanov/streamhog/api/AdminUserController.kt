package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import me.fortumanov.streamhog.errors.NotFoundException
import me.fortumanov.streamhog.library.service.LibraryService
import me.fortumanov.streamhog.requests.CreateUserRequest
import me.fortumanov.streamhog.requests.UpdateUserRequest
import me.fortumanov.streamhog.responses.UserResponse
import me.fortumanov.streamhog.security.domain.StreamhogUser
import me.fortumanov.streamhog.security.service.UserManagementService
import org.springframework.http.HttpStatus
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*

@RestController
@Tag(name = "admin-users")
@RequestMapping("/api/admin/users")
class AdminUserController(
    private val userManagementService: UserManagementService,
    private val libraryService: LibraryService,
) {

    @GetMapping
    fun findUsers(): List<UserResponse> = userManagementService.findAll().map(::toResponse)

    @PostMapping
    fun createUser(@RequestBody request: CreateUserRequest): UserResponse {
        validateLibraries(request.libraryIds)
        return toResponse(
            userManagementService.create(
                username = request.username,
                password = request.password,
                role = request.role,
                permissions = request.permissions,
                allLibraries = request.allLibraries,
                libraryIds = request.libraryIds,
                maxParentalAge = request.maxParentalAge,
                allowUnrated = request.allowUnrated,
            )
        )
    }

    @PutMapping("/{id}")
    fun updateUser(
        @PathVariable id: Long,
        @RequestBody request: UpdateUserRequest,
        authentication: Authentication,
    ): UserResponse {
        val user = findUser(id)
        require(user.username != authentication.name || user.role == request.role) { "You can't change your own role" }
        validateLibraries(request.libraryIds)
        return toResponse(
            userManagementService.update(
                user = user,
                role = request.role,
                newPassword = request.password,
                permissions = request.permissions,
                allLibraries = request.allLibraries,
                libraryIds = request.libraryIds,
                maxParentalAge = request.maxParentalAge,
                allowUnrated = request.allowUnrated,
            )
        )
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteUser(@PathVariable id: Long, authentication: Authentication) {
        val user = findUser(id)
        require(user.username != authentication.name) { "You can't delete yourself" }
        userManagementService.delete(user)
    }

    private fun validateLibraries(ids: Set<Long>) {
        val unknown = ids - libraryService.findAllLibraries().map { it.id }.toSet()
        require(unknown.isEmpty()) { "Unknown libraries $unknown" }
    }

    private fun findUser(id: Long): StreamhogUser =
        userManagementService.findById(id) ?: throw NotFoundException("User with id $id not found")

    private fun toResponse(user: StreamhogUser) = UserResponse(
        id = user.id,
        username = user.username,
        role = user.role,
        permissions = user.permissions,
        allLibraries = user.allLibraries,
        libraryIds = user.libraryIds,
        maxParentalAge = user.maxParentalAge,
        allowUnrated = user.allowUnrated,
        dateCreated = user.dateCreated,
    )
}
