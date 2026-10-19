package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.ScheduledTaskState
import me.fortumanov.streamhog.library.domain.TaskAlreadyRunningException
import me.fortumanov.streamhog.library.domain.TaskResult
import me.fortumanov.streamhog.library.domain.TaskSchedule
import me.fortumanov.streamhog.library.domain.api.ScheduledTaskResponse
import me.fortumanov.streamhog.library.repository.ScheduledTaskStateRepository
import me.fortumanov.streamhog.library.task.ScheduledTask
import me.fortumanov.streamhog.library.task.TaskProgress
import org.springframework.boot.context.event.ApplicationReadyEvent
import org.springframework.context.event.EventListener
import org.springframework.data.repository.findByIdOrNull
import org.springframework.scheduling.TaskScheduler
import org.springframework.scheduling.Trigger
import org.springframework.stereotype.Service
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ScheduledFuture

@Service
class ScheduledTaskService(
    tasks: List<ScheduledTask>,
    private val repository: ScheduledTaskStateRepository,
    private val taskScheduler: TaskScheduler,
) {

    private val logger = loggerFor<ScheduledTaskService>()

    private val tasks = tasks.sortedBy { it.order }.associateBy { it.key }
    private val scheduled = ConcurrentHashMap<String, ScheduledFuture<*>>()
    private val running = ConcurrentHashMap<String, TaskProgress>()

    private val scheduledSince = ConcurrentHashMap<String, LocalDateTime>()

    @EventListener(ApplicationReadyEvent::class)
    fun scheduleAll() {
        tasks.values.forEach { schedule(it, findState(it)) }
    }

    fun findAll(): List<ScheduledTaskResponse> = tasks.values.map { toResponse(it, findState(it)) }

    fun find(key: String): ScheduledTaskResponse? = tasks[key]?.let { toResponse(it, findState(it)) }

    fun update(key: String, enabled: Boolean, schedule: TaskSchedule): ScheduledTaskResponse? {
        val task = tasks[key] ?: return null
        val state = repository.save(
            findState(task).copy(
                enabled = enabled,
                occurrence = schedule.occurrence,
                intervalMinutes = schedule.intervalMinutes,
                timeOfDay = schedule.timeOfDay,
                dayOfWeek = schedule.dayOfWeek,
            )
        )
        schedule(task, state)
        return toResponse(task, state)
    }

    fun start(key: String): Boolean {
        val task = tasks[key] ?: return false
        val progress = TaskProgress()
        if (running.putIfAbsent(key, progress) != null) {
            throw TaskAlreadyRunningException("${task.name} is already running")
        }
        schedule(task, findState(task))
        taskScheduler.schedule({ execute(task, progress) }, Instant.now())
        return true
    }

    private fun runScheduled(task: ScheduledTask) {
        val progress = TaskProgress()
        if (running.putIfAbsent(task.key, progress) != null) {
            logger.info("Skipping scheduled [{}], it is still running", task.name)
            return
        }
        execute(task, progress)
    }

    private fun execute(task: ScheduledTask, progress: TaskProgress) {
        try {
            logger.info("Task [{}] started", task.name)
            val error = runCatching { task.run(progress) }.exceptionOrNull()
            if (error == null) {
                logger.info("Task [{}] finished", task.name)
            } else {
                logger.error("Task [{}] failed with error [{}]", task.name, error.message, error)
            }
            repository.save(
                findState(task).copy(
                    lastStarted = progress.started,
                    lastFinished = LocalDateTime.now(),
                    lastResult = if (error == null) TaskResult.SUCCESS else TaskResult.FAILED,
                    lastError = error?.let { it.message ?: it.javaClass.simpleName },
                )
            )
        } finally {
            running.remove(task.key)
        }
    }

    private fun schedule(task: ScheduledTask, state: ScheduledTaskState) {
        scheduled.remove(task.key)?.cancel(false)
        scheduledSince[task.key] = LocalDateTime.now()
        if (state.enabled) {
            val schedule = state.schedule()
            val trigger = Trigger { context ->
                val now = LocalDateTime.now()
                val after = context.lastScheduledExecution()
                    ?.let { LocalDateTime.ofInstant(it, ZoneId.systemDefault()) }
                    ?.takeIf { it.isAfter(now) }
                    ?: now
                schedule.next(after, anchor(task, findState(task))).atZone(ZoneId.systemDefault()).toInstant()
            }
            taskScheduler.schedule({ runScheduled(task) }, trigger)?.let { scheduled[task.key] = it }
        }
    }

    private fun findState(task: ScheduledTask): ScheduledTaskState =
        repository.findByIdOrNull(task.key) ?: ScheduledTaskState(
            key = task.key,
            enabled = task.defaultEnabled,
            occurrence = task.defaultSchedule.occurrence,
            intervalMinutes = task.defaultSchedule.intervalMinutes,
            timeOfDay = task.defaultSchedule.timeOfDay,
            dayOfWeek = task.defaultSchedule.dayOfWeek,
        )

    private fun anchor(task: ScheduledTask, state: ScheduledTaskState): LocalDateTime =
        running[task.key]?.started ?: state.lastStarted ?: scheduledSince[task.key] ?: LocalDateTime.now()

    private fun ScheduledTaskState.schedule() = TaskSchedule(occurrence, intervalMinutes, timeOfDay, dayOfWeek)

    private fun toResponse(task: ScheduledTask, state: ScheduledTaskState): ScheduledTaskResponse {
        val progress = running[task.key]
        return ScheduledTaskResponse(
            key = task.key,
            name = task.name,
            description = task.description,
            enabled = state.enabled,
            occurrence = state.occurrence,
            intervalMinutes = state.intervalMinutes,
            timeOfDay = state.timeOfDay,
            dayOfWeek = state.dayOfWeek,
            running = progress != null,
            progressCurrent = progress?.current,
            progressTotal = progress?.total,
            lastStarted = state.lastStarted,
            lastFinished = state.lastFinished,
            lastResult = state.lastResult,
            lastError = state.lastError,
            nextRun = if (state.enabled) state.schedule().next(LocalDateTime.now(), anchor(task, state)) else null,
        )
    }
}
