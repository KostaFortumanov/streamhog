package me.fortumanov.streamhog.security.service

import me.fortumanov.streamhog.security.domain.StreamhogUser
import me.fortumanov.streamhog.security.repository.StreamhogUserRepository
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.User
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.security.core.userdetails.UserDetailsService
import org.springframework.security.core.userdetails.UsernameNotFoundException
import org.springframework.stereotype.Service

@Service
class StreamhogUserService(
    private val repository: StreamhogUserRepository,
) : UserDetailsService {

    fun findByUsername(username: String): StreamhogUser? = repository.findByUsername(username)

    override fun loadUserByUsername(username: String): UserDetails =
        repository.findByUsername(username)?.let {
            User(it.username, it.password, listOf(SimpleGrantedAuthority("test")))
        } ?: throw UsernameNotFoundException("User $username not found")
}
