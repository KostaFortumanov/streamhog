package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.ScheduledTaskState
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface ScheduledTaskStateRepository : JpaRepository<ScheduledTaskState, String>
