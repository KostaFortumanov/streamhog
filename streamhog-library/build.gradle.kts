plugins {
    id("streamhog.library-conventions")
}

dependencies {
    implementation(project(":streamhog-commons"))
    implementation(project(":streamhog-configuration"))
    implementation(project(":streamhog-security"))

    implementation(libs.spring.boot.starter.data.jpa)
}
