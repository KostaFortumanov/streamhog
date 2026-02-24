import org.springframework.boot.gradle.tasks.bundling.BootJar

dependencies {
    implementation(project(":streamhog-commons"))
    implementation(libs.springBootStarterSecurity)
    implementation(libs.springBootStarterDataJpa)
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
