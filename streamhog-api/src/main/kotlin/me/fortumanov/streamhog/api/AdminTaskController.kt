package me.fortumanov.streamhog.api

import io.swagger.v3.oas.annotations.tags.Tag
import me.fortumanov.streamhog.errors.NotFoundException
import me.fortumanov.streamhog.library.domain.TaskSchedule
import me.fortumanov.streamhog.library.domain.api.ScheduledTaskResponse
import me.fortumanov.streamhog.library.service.ScheduledTaskService
import me.fortumanov.streamhog.requests.ScheduledTaskUpdateRequest
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

@RestController
@Tag(name = "admin-tasks")
@RequestMapping("/api/admin/tasks")
class AdminTaskController(private val scheduledTaskService: ScheduledTaskService) {

    @GetMapping
    fun findTasks(): List<ScheduledTaskResponse> = scheduledTaskService.findAll()

    @PutMapping("/{key}")
    fun updateTask(@PathVariable key: String, @RequestBody request: ScheduledTaskUpdateRequest): ScheduledTaskResponse =
        scheduledTaskService.update(
            key = key,
            enabled = request.enabled,
            schedule = TaskSchedule.of(
                occurrence = request.occurrence,
                intervalMinutes = request.intervalMinutes,
                timeOfDay = request.timeOfDay,
                dayOfWeek = request.dayOfWeek,
            ),
        ) ?: throw notFound(key)

    @PostMapping("/{key}/run")
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun runTask(@PathVariable key: String): ScheduledTaskResponse {
        if (!scheduledTaskService.start(key)) throw notFound(key)
        return scheduledTaskService.find(key) ?: throw notFound(key)
    }

    private fun notFound(key: String) = NotFoundException("Task [$key] not found")
}
