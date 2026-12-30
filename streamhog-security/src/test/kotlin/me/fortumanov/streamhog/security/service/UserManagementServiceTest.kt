package me.fortumanov.streamhog.security.service

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.commons.config.CacheKeys
import me.fortumanov.streamhog.security.domain.StreamhogUser
import me.fortumanov.streamhog.security.domain.UserPermission
import me.fortumanov.streamhog.security.domain.UserRole
import me.fortumanov.streamhog.security.repository.StreamhogUserRepository
import org.mockito.Mockito.*
import org.springframework.cache.Cache
import org.springframework.cache.CacheManager
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder

class UserManagementServiceTest : FunSpec({

    val repository = mock<StreamhogUserRepository>()
    val sessionService = mock<SessionService>()
    val cacheManager = mock<CacheManager>()
    val sessionCache = mock<Cache>()
    val passwordEncoder = BCryptPasswordEncoder()
    val service = UserManagementService(repository, passwordEncoder, sessionService, cacheManager)

    val user = StreamhogUser(
        id = 2L,
        username = "viewer",
        password = passwordEncoder.encode("old-password")!!,
        role = UserRole.USER,
    )

    fun anyUser(): StreamhogUser = any(StreamhogUser::class.java) ?: user

    beforeTest {
        reset(repository, sessionService, cacheManager, sessionCache)
        `when`(cacheManager.getCache(CacheKeys.SESSION_BY_TOKEN)).thenReturn(sessionCache)
        `when`(repository.save(anyUser())).thenAnswer { it.arguments[0] }
    }

    test("should create user with trimmed username and encoded password") {
        val created = service.create(" viewer ", "password123", UserRole.USER)

        created.username shouldBe "viewer"
        passwordEncoder.matches("password123", created.password) shouldBe true
    }

    test("should reject duplicate username and short password") {
        `when`(repository.existsByUsernameIgnoreCase("Viewer")).thenReturn(true)

        shouldThrow<IllegalArgumentException> { service.create("Viewer", "password123", UserRole.USER) }
        shouldThrow<IllegalArgumentException> { service.create("other", "short", UserRole.USER) }
        verify(repository, never()).save(anyUser())
    }

    test("should create initial admin only while no users exist") {
        `when`(repository.count()).thenReturn(0L)
        service.createInitialAdmin("admin", "password123").role shouldBe UserRole.ADMIN

        `when`(repository.count()).thenReturn(1L)
        shouldThrow<IllegalArgumentException> { service.createInitialAdmin("other", "password123") }
    }

    test("should reset password and revoke all sessions") {
        val updated = service.update(user, UserRole.USER, "new-password")

        passwordEncoder.matches("new-password", updated.password) shouldBe true
        verify(sessionService).revokeAllSessions(updated)
    }

    test("should keep password and sessions when only role changes") {
        val updated = service.update(user, UserRole.ADMIN, "")

        updated.password shouldBe user.password
        updated.role shouldBe UserRole.ADMIN
        verify(sessionService, never()).revokeAllSessions(anyUser())
        verify(sessionCache).clear()
    }

    test("should update permissions and clear cached sessions") {
        val updated = service.update(
            user, UserRole.USER, null, setOf(UserPermission.MANAGE_SUBTITLES), allLibraries = false, setOf(1L),
        )

        updated.effectivePermissions shouldBe setOf(UserPermission.MANAGE_SUBTITLES)
        updated.canAccessAllLibraries shouldBe false
        updated.libraryIds shouldBe setOf(1L)
        verify(sessionCache).clear()
    }

    test("should give admins every permission and library") {
        val admin = user.copy(role = UserRole.ADMIN, allLibraries = false)

        admin.effectivePermissions shouldBe UserPermission.entries.toSet()
        admin.canAccessAllLibraries shouldBe true
    }

    test("should change password and revoke other sessions") {
        service.changePassword(user, "old-password", "new-password", "token")

        verify(sessionService).revokeOtherSessions(user, "token")
    }

    test("should reject wrong current password") {
        shouldThrow<IllegalArgumentException> {
            service.changePassword(user, "wrong-password", "new-password", "token")
        }.message shouldBe "Current password is incorrect"
        verify(repository, never()).save(anyUser())
    }
})
