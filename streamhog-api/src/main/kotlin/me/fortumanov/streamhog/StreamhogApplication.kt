package me.fortumanov.streamhog

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableAsync

@EnableAsync
@SpringBootApplication
class StreamhogApplication

fun main(args: Array<String>) {
    runApplication<StreamhogApplication>(*args)
}
