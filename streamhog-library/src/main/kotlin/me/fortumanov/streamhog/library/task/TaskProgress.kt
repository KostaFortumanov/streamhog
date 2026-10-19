package me.fortumanov.streamhog.library.task

import java.time.LocalDateTime

class TaskProgress {

    val started: LocalDateTime = LocalDateTime.now()

    @Volatile
    var current: Int = 0

    @Volatile
    var total: Int = 0
}
