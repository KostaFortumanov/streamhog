package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import me.fortumanov.streamhog.configuration.domain.api.SettingsGroupResponse
import me.fortumanov.streamhog.configuration.service.SettingsService
import me.fortumanov.streamhog.requests.SettingUpdateRequest
import org.springframework.web.bind.annotation.*

@RestController
@Tag(name = "admin-settings")
@RequestMapping("/api/admin/settings")
class AdminSettingsController(private val settingsService: SettingsService) {

    @GetMapping
    fun findServerSettings(): List<SettingsGroupResponse> = settingsService.findServerSettings()

    @PutMapping
    fun saveServerSettings(@RequestBody request: List<SettingUpdateRequest>): List<SettingsGroupResponse> {
        settingsService.saveServerSettings(request.associate { it.key to it.value })
        return settingsService.findServerSettings()
    }
}
