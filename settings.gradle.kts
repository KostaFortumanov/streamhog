pluginManagement {
    includeBuild("build-logic")
}

rootProject.name = "streamhog"

include("streamhog-api")
include("streamhog-commons")
include("streamhog-configuration")
include("streamhog-library")
include("streamhog-omdb")
include("streamhog-opensubtitles")
include("streamhog-security")
include("streamhog-tmdb")
