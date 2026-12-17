package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import me.fortumanov.streamhog.configuration.domain.api.SettingsGroupResponse
import me.fortumanov.streamhog.configuration.service.PlaybackConfiguration
import me.fortumanov.streamhog.configuration.service.SettingsService
import me.fortumanov.streamhog.configuration.service.UserPlaybackConfiguration
import me.fortumanov.streamhog.configuration.service.UserSubtitlesConfiguration
import me.fortumanov.streamhog.requests.SettingUpdateRequest
import me.fortumanov.streamhog.responses.ClientSettingsResponse
import me.fortumanov.streamhog.security.service.StreamhogUserService
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.*

@RestController
@Tag(name = "settings")
@RequestMapping("/api/settings")
class SettingsController(
    private val settingsService: SettingsService,
    private val playbackConfiguration: PlaybackConfiguration,
    private val userPlaybackConfiguration: UserPlaybackConfiguration,
    private val subtitlesConfiguration: UserSubtitlesConfiguration,
    private val userService: StreamhogUserService,
) {

    @GetMapping("/user")
    fun findUserSettings(authentication: Authentication): List<SettingsGroupResponse> =
        settingsService.findUserSettings(currentUserId(authentication))

    @PutMapping("/user")
    fun saveUserSettings(
        @RequestBody request: List<SettingUpdateRequest>,
        authentication: Authentication,
    ): List<SettingsGroupResponse> {
        val userId = currentUserId(authentication)
        settingsService.saveUserSettings(userId, request.associate { it.key to it.value })
        return settingsService.findUserSettings(userId)
    }

    @GetMapping("/client")
    fun findClientSettings(authentication: Authentication): ClientSettingsResponse {
        val userId = currentUserId(authentication)
        return ClientSettingsResponse(
            progressReportIntervalSeconds = playbackConfiguration.progressReportIntervalSeconds,
            seekBackSeconds = userPlaybackConfiguration.seekBackSeconds(userId),
            seekForwardSeconds = userPlaybackConfiguration.seekForwardSeconds(userId),
            autoplayEnabled = userPlaybackConfiguration.autoplayEnabled(userId),
            idleCheckEnabled = userPlaybackConfiguration.idleCheckEnabled(userId),
            idleCheckMinutes = userPlaybackConfiguration.idleCheckMinutes(userId),
            idleCheckEpisodes = userPlaybackConfiguration.idleCheckEpisodes(userId),
            subtitleFontSize = subtitlesConfiguration.fontSize(userId),
            subtitleTextColor = subtitlesConfiguration.textColor(userId),
            subtitleBackgroundColor = subtitlesConfiguration.backgroundColor(userId),
            subtitleBackgroundOpacity = subtitlesConfiguration.backgroundOpacity(userId),
            subtitleEdgeStyle = subtitlesConfiguration.edgeStyle(userId),
        )
    }

    private fun currentUserId(authentication: Authentication): Long =
        userService.findByUsername(authentication.name)?.id
            ?: throw IllegalStateException("No authenticated user")
}
