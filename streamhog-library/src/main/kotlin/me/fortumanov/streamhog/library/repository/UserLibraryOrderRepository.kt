package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.library.domain.UserLibraryOrder
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface UserLibraryOrderRepository : JpaRepository<UserLibraryOrder, Long> {

    fun findByUserId(userId: Long): List<UserLibraryOrder>

    @Modifying
    @Query("delete from UserLibraryOrder o where o.userId = :userId")
    fun deleteByUserId(userId: Long): Int
}
