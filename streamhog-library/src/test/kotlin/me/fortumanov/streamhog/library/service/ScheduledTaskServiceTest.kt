package me.fortumanov.streamhog.library.service

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import me.fortumanov.streamhog.library.domain.*
import me.fortumanov.streamhog.library.repository.ScheduledTaskStateRepository
import me.fortumanov.streamhog.library.task.ScheduledTask
import me.fortumanov.streamhog.library.task.TaskProgress
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.*
import org.springframework.scheduling.TaskScheduler
import java.time.Instant
import java.util.*

class ScheduledTaskServiceTest : FunSpec({

    class TestTask(private val block: (TaskProgress) -> Unit) : ScheduledTask {

        override val key = "test"
        override val name = "Test"
        override val description = "Test task"
        override val order = 1
        override val defaultSchedule = TaskSchedule(TaskOccurrence.INTERVAL, intervalMinutes = 60)
        override fun run(progress: TaskProgress) = block(progress)
    }

    fun repository(): ScheduledTaskStateRepository = mock<ScheduledTaskStateRepository>().also {
        `when`(it.findById(anyString())).thenReturn(Optional.empty())
        `when`(it.save(any(ScheduledTaskState::class.java))).thenAnswer { invocation -> invocation.getArgument(0) }
    }

    fun savedState(repository: ScheduledTaskStateRepository): ScheduledTaskState {
        val captor = ArgumentCaptor.forClass(ScheduledTaskState::class.java)
        verify(repository).save(captor.capture())
        return captor.value
    }

    test("runs the task and records success") {
        val repository = repository()
        val scheduler = mock<TaskScheduler>()
        `when`(scheduler.schedule(any(Runnable::class.java), any(Instant::class.java))).thenAnswer {
            it.getArgument<Runnable>(0).run()
            null
        }
        val service = ScheduledTaskService(listOf(TestTask { it.total = 2; it.current = 2 }), repository, scheduler)

        service.start("test") shouldBe true

        savedState(repository).lastResult shouldBe TaskResult.SUCCESS
        service.find("test")?.running shouldBe false
    }

    test("records the error of a failed task") {
        val repository = repository()
        val scheduler = mock<TaskScheduler>()
        `when`(scheduler.schedule(any(Runnable::class.java), any(Instant::class.java))).thenAnswer {
            it.getArgument<Runnable>(0).run()
            null
        }
        val service = ScheduledTaskService(listOf(TestTask { error("boom") }), repository, scheduler)

        service.start("test")

        val state = savedState(repository)
        state.lastResult shouldBe TaskResult.FAILED
        state.lastError shouldBe "boom"
    }

    test("refuses to start a task that is already running") {
        val service = ScheduledTaskService(listOf(TestTask {}), repository(), mock<TaskScheduler>())

        service.start("test") shouldBe true
        service.find("test")?.running shouldBe true
        shouldThrow<TaskAlreadyRunningException> { service.start("test") }
    }

    test("tasks are disabled unless they enable themselves by default") {
        val service = ScheduledTaskService(listOf(TestTask {}), repository(), mock<TaskScheduler>())

        service.find("test")?.enabled shouldBe false
        service.find("test")?.nextRun shouldBe null
    }

    test("returns false for an unknown task") {
        ScheduledTaskService(emptyList(), repository(), mock<TaskScheduler>()).start("missing") shouldBe false
    }
})
