import org.springframework.boot.gradle.tasks.bundling.BootJar

dependencies {
    implementation(project(":streamhog-commons"))

    implementation(libs.springBootStarterWebmvc)
    implementation(libs.springBootStarterDataJpa)
    implementation(libs.kotlinReflect)
    implementation(libs.jacksonModuleKotlin)

    testImplementation(libs.springBootStarterTest)
    testImplementation(libs.kotlinTestJunit5)
}

tasks.named<BootJar>("bootJar") {
    enabled = false
}

tasks.named<Jar>("jar") {
    enabled = true
}
