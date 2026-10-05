package me.fortumanov.streamhog.configuration.service

import org.springframework.stereotype.Component

@Component
class SetupConfiguration internal constructor(private val store: ConfigurationStore) {

    val inProgress: Boolean
        get() = store.value(IN_PROGRESS_KEY) == "true"

    fun markInProgress() = store.save(mapOf(IN_PROGRESS_KEY to "true"))

    fun markComplete() = store.save(mapOf(IN_PROGRESS_KEY to null))

    companion object {

        private const val IN_PROGRESS_KEY = "setup.in_progress"
    }
}
