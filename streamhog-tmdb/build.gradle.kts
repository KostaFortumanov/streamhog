import org.springframework.boot.gradle.tasks.bundling.BootJar

dependencies {
    implementation(project(":streamhog-commons"))
    implementation(project(":streamhog-configuration"))
    implementation(project(":streamhog-library"))
    implementation(project(":streamhog-omdb"))
}

tasks.named<BootJar>("bootJar") {
    enabled = false
}

tasks.named<Jar>("jar") {
    enabled = true
}
