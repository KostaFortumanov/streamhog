plugins {
    id("streamhog.library-conventions")
}

dependencies {
    implementation(project(":streamhog-commons"))
    implementation(project(":streamhog-configuration"))
    implementation(project(":streamhog-library"))
    implementation(project(":streamhog-omdb"))
}
