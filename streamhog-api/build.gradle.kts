dependencies {
    implementation(project(":streamhog-commons"))
    implementation(project(":streamhog-library"))
    implementation(project(":streamhog-omdb"))
    implementation(project(":streamhog-security"))
    implementation(project(":streamhog-tmdb"))

    implementation(libs.springBootH2console)
    implementation(libs.springBootStarterSecurity)
    implementation(libs.springBootStarterDataJpa)
    implementation(libs.springBootStarterFlyway)
    implementation(libs.springBootStarterWebmvc)
    implementation(libs.kotlinReflect)
    implementation(libs.jacksonModuleKotlin)

    runtimeOnly(libs.h2)

    testImplementation(libs.springBootStarterDataJpaTest)
    testImplementation(libs.springBootStarterFlywayTest)
    testImplementation(libs.springBootStarterWebmvcTest)
    testImplementation(libs.springBootStarterSecurityTest)
    testImplementation(libs.kotlinTestJunit5)
    testRuntimeOnly(libs.junitPlatformLauncher)
}
