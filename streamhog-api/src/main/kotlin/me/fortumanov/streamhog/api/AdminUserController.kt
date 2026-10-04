package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import me.fortumanov.streamhog.errors.NotFoundException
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
class AdminUserController(private val userManagementService: UserManagementService) {

    @GetMapping
    fun findUsers(): List<UserResponse> = userManagementService.findAll().map(::toResponse)

    @PostMapping
    fun createUser(@RequestBody request: CreateUserRequest): UserResponse =
        toResponse(userManagementService.create(request.username, request.password, request.role))

    @PutMapping("/{id}")
    fun updateUser(
        @PathVariable id: Long,
        @RequestBody request: UpdateUserRequest,
        authentication: Authentication,
    ): UserResponse {
        val user = findUser(id)
        require(user.username != authentication.name || user.role == request.role) { "You can't change your own role" }
        return toResponse(userManagementService.update(user, request.role, request.password))
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteUser(@PathVariable id: Long, authentication: Authentication) {
        val user = findUser(id)
        require(user.username != authentication.name) { "You can't delete yourself" }
        userManagementService.delete(user)
    }

    private fun findUser(id: Long): StreamhogUser =
        userManagementService.findById(id) ?: throw NotFoundException("User with id $id not found")

    private fun toResponse(user: StreamhogUser) = UserResponse(
        id = user.id,
        username = user.username,
        role = user.role,
        dateCreated = user.dateCreated,
    )
}
