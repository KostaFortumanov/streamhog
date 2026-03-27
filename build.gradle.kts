import org.jetbrains.kotlin.allopen.gradle.AllOpenExtension

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.spring) apply false
    alias(libs.plugins.kotlin.jpa) apply false
    alias(libs.plugins.spring.boot) apply false
    alias(libs.plugins.spring.dependency.management) apply false
}

group = "me.fortumanov"
version = "0.0.1-SNAPSHOT"
description = "streamhog"

subprojects {
    apply(plugin = "org.jetbrains.kotlin.jvm")
    apply(plugin = "org.jetbrains.kotlin.plugin.spring")
    apply(plugin = "org.jetbrains.kotlin.plugin.jpa")
    apply(plugin = "org.springframework.boot")
    apply(plugin = "io.spring.dependency-management")

    repositories {
        mavenCentral()
    }

    dependencies {
        val libs = rootProject.libs

        implementation(libs.spring.boot.starter.webmvc)
        implementation(libs.kotlin.reflect)
        implementation(libs.jackson.module.kotlin)
        implementation(libs.jackson2.module.kotlin)

        testImplementation(libs.spring.boot.starter.test)
        testImplementation(libs.kotest.runner.junit5)
        testImplementation(libs.kotest.assertions.core)
    }

    kotlin {
        compilerOptions {
            freeCompilerArgs.addAll(
                "-Xjsr305=strict",
                "-Xannotation-default-target=param-property",
                "-Xname-based-destructuring=complete",
            )
        }
    }

    extensions.configure<JavaPluginExtension> {
        toolchain {
            languageVersion = JavaLanguageVersion.of(21)
        }
    }

    extensions.configure<AllOpenExtension> {
        annotation("jakarta.persistence.Entity")
        annotation("jakarta.persistence.MappedSuperclass")
        annotation("jakarta.persistence.Embeddable")
    }

    tasks.withType<Test> {
        useJUnitPlatform()
    }
}

repositories {
    mavenCentral()
}
