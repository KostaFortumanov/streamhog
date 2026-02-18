package me.fortumanov.streamhog

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class StreamhogApplication

fun main(args: Array<String>) {
    runApplication<StreamhogApplication>(*args)
}
