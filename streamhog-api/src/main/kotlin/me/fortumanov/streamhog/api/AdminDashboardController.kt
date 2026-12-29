package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import me.fortumanov.streamhog.commons.util.authToken
import me.fortumanov.streamhog.errors.NotFoundException
import me.fortumanov.streamhog.library.domain.StatisticsGrouping
import me.fortumanov.streamhog.library.domain.StatisticsPeriod
import me.fortumanov.streamhog.library.domain.api.ActivePlaybackResponse
import me.fortumanov.streamhog.library.domain.api.LibraryStatisticsResponse
import me.fortumanov.streamhog.library.domain.api.NetworkUsageResponse
import me.fortumanov.streamhog.library.domain.api.RecentWatchPageResponse
import me.fortumanov.streamhog.library.domain.api.StorageResponse
import me.fortumanov.streamhog.library.domain.api.SystemUsageResponse
import me.fortumanov.streamhog.library.domain.api.WatchStatisticsResponse
import me.fortumanov.streamhog.library.service.ActivityService
import me.fortumanov.streamhog.library.service.NetworkUsageService
import me.fortumanov.streamhog.library.service.StatisticsService
import me.fortumanov.streamhog.library.service.StorageService
import me.fortumanov.streamhog.library.service.SystemUsageService
import me.fortumanov.streamhog.responses.SessionResponse
import me.fortumanov.streamhog.security.domain.StreamhogSession
import me.fortumanov.streamhog.security.service.SessionService
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@Tag(name = "admin-dashboard")
@RequestMapping("/api/admin/dashboard")
class AdminDashboardController(
    private val activityService: ActivityService,
    private val networkUsageService: NetworkUsageService,
    private val systemUsageService: SystemUsageService,
    private val storageService: StorageService,
    private val statisticsService: StatisticsService,
    private val sessionService: SessionService,
) {

    @GetMapping("/activity")
    fun findActivity(): List<ActivePlaybackResponse> = activityService.findActive()

    @GetMapping("/sessions")
    fun findSessions(request: HttpServletRequest): List<SessionResponse> {
        val currentId = currentSession(request)?.id
        return sessionService.findSessions().map {
            SessionResponse(
                id = it.id,
                username = it.user.username,
                deviceName = it.deviceName,
                dateCreated = it.dateCreated,
                lastUsed = it.lastUsed,
                current = it.id == currentId,
            )
        }
    }

    @DeleteMapping("/sessions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteSession(@PathVariable id: Long, request: HttpServletRequest) {
        require(id != currentSession(request)?.id) { "You can't remove the session you are using" }
        if (!sessionService.revokeSession(id)) {
            throw NotFoundException("Session with id [$id] not found")
        }
        activityService.stopPlayback(id)
    }

    @GetMapping("/network")
    fun findNetworkUsage(): NetworkUsageResponse = networkUsageService.findUsage()

    @GetMapping("/system")
    fun findSystemUsage(): SystemUsageResponse = systemUsageService.findUsage()

    @GetMapping("/recently_watched")
    fun findRecentlyWatched(
        @RequestParam(required = false) userId: Long?,
        @RequestParam(defaultValue = "ALL") period: StatisticsPeriod,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") pageSize: Int,
    ): RecentWatchPageResponse = activityService.findRecentlyWatched(userId, period, page, pageSize)

    @GetMapping("/statistics/library")
    fun findLibraryStatistics(): LibraryStatisticsResponse = statisticsService.findLibraryStatistics()

    @GetMapping("/statistics/watching")
    fun findWatchStatistics(
        @RequestParam period: StatisticsPeriod,
        @RequestParam grouping: StatisticsGrouping,
        @RequestParam(required = false) userId: Long?,
    ): WatchStatisticsResponse = statisticsService.findWatchStatistics(period, grouping, userId)

    @GetMapping("/storage")
    fun findStorage(): StorageResponse = storageService.findStorage()

    private fun currentSession(request: HttpServletRequest): StreamhogSession? =
        request.authToken()?.let(sessionService::findSessionByToken)
}
