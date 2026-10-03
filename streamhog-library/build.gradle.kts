import org.springframework.boot.gradle.tasks.bundling.BootJar

dependencies {
    implementation(project(":streamhog-commons"))
    implementation(project(":streamhog-configuration"))
    implementation(project(":streamhog-security"))

    implementation(libs.spring.boot.starter.data.jpa)
}

tasks.named<BootJar>("bootJar") {
    enabled = false
}

tasks.named<Jar>("jar") {
    enabled = true
}
