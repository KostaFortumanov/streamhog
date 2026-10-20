plugins {
    id("streamhog.library-conventions")
}

dependencies {
    implementation(project(":streamhog-commons"))
    implementation(libs.spring.boot.starter.data.jpa)
}
