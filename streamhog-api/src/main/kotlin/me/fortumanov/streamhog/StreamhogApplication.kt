package me.fortumanov.streamhog

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.cache.annotation.EnableCaching
import org.springframework.scheduling.annotation.EnableAsync

@EnableAsync
@EnableCaching
@SpringBootApplication
class StreamhogApplication

fun main(args: Array<String>) {
    runApplication<StreamhogApplication>(*args)
}
