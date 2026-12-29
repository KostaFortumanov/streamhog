plugins {
    id("streamhog.kotlin-conventions")
}

dependencies {
    implementation(project(":streamhog-commons"))
    implementation(project(":streamhog-configuration"))
    implementation(project(":streamhog-library"))
    implementation(project(":streamhog-omdb"))
    implementation(project(":streamhog-opensubtitles"))
    implementation(project(":streamhog-security"))
    implementation(project(":streamhog-tmdb"))

    implementation(libs.spring.boot.h2console)
    implementation(libs.spring.boot.starter.security)
    implementation(libs.spring.boot.starter.data.jpa)
    implementation(libs.spring.boot.starter.flyway)
    implementation(libs.spring.boot.starter.cache)
    implementation(libs.spring.boot.starter.websocket)
    implementation(libs.springdoc.openapi.starter.webmvc.ui)

    runtimeOnly(libs.h2)

    testImplementation(libs.spring.boot.starter.data.jpa.test)
    testImplementation(libs.spring.boot.starter.flyway.test)
    testImplementation(libs.spring.boot.starter.webmvc.test)
    testImplementation(libs.spring.boot.starter.security.test)
}
