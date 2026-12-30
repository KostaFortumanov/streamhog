package me.fortumanov.streamhog.security.configuration

import me.fortumanov.streamhog.security.domain.UserPermission
import me.fortumanov.streamhog.security.domain.UserRole
import me.fortumanov.streamhog.security.service.StreamhogUserService
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpStatus
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.ProviderManager
import org.springframework.security.authentication.dao.DaoAuthenticationProvider
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.HttpStatusEntryPoint
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter

@Configuration
@EnableWebSecurity
class SecurityConfig(
    private val tokenFilter: TokenFilter,
    private val userService: StreamhogUserService,
) {

    @Bean
    fun filterChain(http: HttpSecurity): SecurityFilterChain = http
        .csrf { csrf -> csrf.disable() }
        .sessionManagement { session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
        .authorizeHttpRequests { http ->
            http.requestMatchers("/api/login", "/api/setup/**", "/error", "/api-docs").permitAll()
                .requestMatchers("/api/admin/subtitles/**", "/api/admin/media/*/subtitles/**")
                .hasAuthority(UserPermission.MANAGE_SUBTITLES.name)
                .requestMatchers("/api/admin/TV_SHOW/**", "/api/admin/SEASON/**", "/api/admin/MEDIA_ITEM/**")
                .hasAuthority(UserPermission.EDIT_METADATA.name)
                .requestMatchers("/api/admin/**").hasAuthority(UserRole.ADMIN.name)
                .anyRequest().authenticated()
        }
        .exceptionHandling { exceptions ->
            exceptions.authenticationEntryPoint(HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
        }
        .addFilterBefore(tokenFilter, UsernamePasswordAuthenticationFilter::class.java)
        .build()

    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    @Bean
    fun authenticationManager(passwordEncoder: PasswordEncoder): AuthenticationManager =
        ProviderManager(
            DaoAuthenticationProvider(userService).apply {
                setPasswordEncoder(passwordEncoder)
            },
        )
}
