package me.fortumanov.streamhog.library.repository

import me.fortumanov.streamhog.commons.config.CacheKeys
import me.fortumanov.streamhog.library.domain.Image
import org.springframework.cache.annotation.CacheEvict
import org.springframework.cache.annotation.Cacheable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

@Repository
interface ImageRepository : JpaRepository<Image, Long> {

    @Cacheable(CacheKeys.IMAGE_BY_ID)
    @Query("select i from Image i where i.id = :id")
    fun findCachedById(@Param("id") id: Long): Image?

    @CacheEvict(CacheKeys.IMAGE_BY_ID, key = "#p0.id")
    override fun delete(entity: Image)
}
