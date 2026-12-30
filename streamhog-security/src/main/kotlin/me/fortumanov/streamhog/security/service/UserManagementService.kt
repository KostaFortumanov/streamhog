package me.fortumanov.streamhog.security.service

import me.fortumanov.streamhog.commons.config.CacheKeys
import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.security.domain.StreamhogUser
import me.fortumanov.streamhog.security.domain.UserPermission
import me.fortumanov.streamhog.security.domain.UserRole
import me.fortumanov.streamhog.security.repository.StreamhogUserRepository
import org.springframework.cache.CacheManager
import org.springframework.cache.annotation.CacheEvict
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service

@Service
class UserManagementService(
    private val repository: StreamhogUserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val sessionService: SessionService,
    private val cacheManager: CacheManager,
) {

    val logger = loggerFor<UserManagementService>()

    fun findAll(): List<StreamhogUser> = repository.findAllByOrderByIdAsc()

    fun hasUsers(): Boolean = repository.count() > 0

    fun findById(id: Long): StreamhogUser? = repository.findById(id).orElse(null)

    @CacheEvict(CacheKeys.USER_BY_USERNAME, allEntries = true)
    fun create(
        username: String,
        password: String,
        role: UserRole,
        permissions: Set<UserPermission> = emptySet(),
        allLibraries: Boolean = true,
        libraryIds: Set<Long> = emptySet(),
        maxParentalAge: Int? = null,
        allowUnrated: Boolean = false,
    ): StreamhogUser {
        val trimmed = username.trim()
        require(trimmed.isNotEmpty()) { "Username is required" }
        require(!repository.existsByUsernameIgnoreCase(trimmed)) { "Username $trimmed is already taken" }
        validatePassword(password)
        validateParentalAge(maxParentalAge)

        logger.info("Creating user [{}] with role [{}]", trimmed, role)
        return repository.save(
            StreamhogUser(
                id = 0L,
                username = trimmed,
                password = passwordEncoder.encode(password)!!,
                role = role,
                permissions = permissions,
                allLibraries = allLibraries,
                libraryIds = if (allLibraries) emptySet() else libraryIds,
                maxParentalAge = maxParentalAge,
                allowUnrated = allowUnrated,
            )
        )
    }

    @Synchronized
    fun createInitialAdmin(username: String, password: String): StreamhogUser {
        require(!hasUsers()) { "Setup already completed" }
        return create(username, password, UserRole.ADMIN)
    }

    @CacheEvict(cacheNames = [CacheKeys.USER_BY_USERNAME, CacheKeys.LIBRARY_FILTER_OPTIONS], allEntries = true)
    fun update(
        user: StreamhogUser,
        role: UserRole,
        newPassword: String?,
        permissions: Set<UserPermission> = user.permissions,
        allLibraries: Boolean = user.allLibraries,
        libraryIds: Set<Long> = user.libraryIds,
        maxParentalAge: Int? = user.maxParentalAge,
        allowUnrated: Boolean = user.allowUnrated,
    ): StreamhogUser {
        val password = newPassword?.takeIf { it.isNotEmpty() }
        password?.let(::validatePassword)
        validateParentalAge(maxParentalAge)

        logger.info("Updating user [{}] with role [{}]", user.username, role)
        val saved = repository.save(
            user.copy(
                role = role,
                permissions = permissions,
                allLibraries = allLibraries,
                libraryIds = if (allLibraries) emptySet() else libraryIds,
                maxParentalAge = maxParentalAge,
                allowUnrated = allowUnrated,
                password = password?.let { passwordEncoder.encode(it)!! } ?: user.password,
            )
        )
        if (password != null) {
            sessionService.revokeAllSessions(saved)
        } else {
            cacheManager.getCache(CacheKeys.SESSION_BY_TOKEN)?.clear()
        }
        return saved
    }

    @CacheEvict(CacheKeys.USER_BY_USERNAME, allEntries = true)
    fun delete(user: StreamhogUser) {
        logger.info("Deleting user [{}]", user.username)
        sessionService.revokeAllSessions(user)
        repository.delete(user)
    }

    @CacheEvict(CacheKeys.USER_BY_USERNAME, allEntries = true)
    fun changePassword(user: StreamhogUser, currentPassword: String, newPassword: String, currentToken: String) {
        require(passwordEncoder.matches(currentPassword, user.password)) { "Current password is incorrect" }
        validatePassword(newPassword)

        logger.info("Changing password for user [{}]", user.username)
        repository.save(user.copy(password = passwordEncoder.encode(newPassword)!!))
        sessionService.revokeOtherSessions(user, currentToken)
    }

    private fun validateParentalAge(age: Int?) {
        require(age == null || age in 0..MAX_PARENTAL_AGE) { "Parental age limit must be between 0 and $MAX_PARENTAL_AGE" }
    }

    private fun validatePassword(password: String) {
        require(password.length >= MIN_PASSWORD_LENGTH) {
            "Password must be at least $MIN_PASSWORD_LENGTH characters"
        }
    }

    companion object {

        const val MIN_PASSWORD_LENGTH = 8
        const val MAX_PARENTAL_AGE = 18
    }
}
