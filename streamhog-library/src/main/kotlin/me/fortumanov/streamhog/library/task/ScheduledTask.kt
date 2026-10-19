package me.fortumanov.streamhog.library.task

import me.fortumanov.streamhog.library.domain.TaskSchedule

interface ScheduledTask {

    val key: String
    val name: String
    val description: String
    val order: Int
    val defaultEnabled: Boolean
        get() = false
    val defaultSchedule: TaskSchedule

    fun run(progress: TaskProgress)
}
