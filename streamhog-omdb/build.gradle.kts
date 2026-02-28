import org.springframework.boot.gradle.tasks.bundling.BootJar

dependencies {
    implementation(project(":streamhog-commons"))
    implementation(project(":streamhog-library"))

    implementation(libs.springBootStarterWebmvc)
    implementation(libs.kotlinReflect)

    testImplementation(libs.springBootStarterTest)
    testImplementation(libs.kotlinTestJunit5)
}

tasks.named<BootJar>("bootJar") {
    enabled = false
}

tasks.named<Jar>("jar") {
    enabled = true
}
