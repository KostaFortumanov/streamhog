plugins {
    id("streamhog.kotlin-conventions")
}

tasks.bootJar {
    enabled = false
}

tasks.jar {
    enabled = true
}
