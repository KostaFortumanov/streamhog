package me.fortumanov.streamhog.api

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api")
class TestController() {

    @GetMapping("/admin")
    fun adminTest() = "admin"

    @GetMapping("/test")
    fun test() = "test"
}
