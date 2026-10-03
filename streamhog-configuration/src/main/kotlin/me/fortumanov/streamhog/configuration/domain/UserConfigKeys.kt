package me.fortumanov.streamhog.configuration.domain

object UserConfigKeys {

    object Home : ConfigGroup("home", "Home") {

        val PREFER_EPISODE_THUMBNAIL = key(
            name = "prefer_episode_thumbnail",
            type = ConfigType.BOOLEAN,
            default = "true",
            label = "Prefer episode thumbnails",
            description = "Show episode thumbnails in continue watching and next up instead of the tv show thumbnail",
        )
    }

    object Playback : ConfigGroup("playback", "Playback") {

        val SEEK_BACK_SECONDS = key(
            name = "seek_back_seconds",
            type = ConfigType.INTEGER,
            default = "10",
            label = "Seek back (seconds)",
            description = "Rewind button, left arrow and J key",
            min = 1,
            max = 600,
        )
        val SEEK_FORWARD_SECONDS = key(
            name = "seek_forward_seconds",
            type = ConfigType.INTEGER,
            default = "30",
            label = "Seek forward (seconds)",
            description = "Fast forward button, right arrow and L key",
            min = 1,
            max = 600,
        )
    }

    object Subtitles : ConfigGroup("subtitles", "Subtitles") {

        val PREFERRED_LANGUAGE = key(
            name = "preferred_language",
            type = ConfigType.ENUM,
            default = "",
            label = "Preferred language",
            description = "Subtitles in this language are turned on when you haven't picked any for a video",
            options = listOf(
                ConfigOption(
                    value = "",
                    label = "None",
                ),
            ) + LanguageOptions.languages,
        )
        val FONT_SIZE = enumKey(
            name = "font_size",
            default = SubtitleFontSize.MEDIUM,
            label = "Font size",
        )
        val TEXT_COLOR = key(
            name = "text_color",
            type = ConfigType.COLOR,
            default = "#ffffff",
            label = "Text color",
        )
        val BACKGROUND_COLOR = key(
            name = "background_color",
            type = ConfigType.COLOR,
            default = "#000000",
            label = "Background color",
        )
        val BACKGROUND_OPACITY = key(
            name = "background_opacity",
            type = ConfigType.INTEGER,
            default = "0",
            label = "Background opacity (%)",
            description = "0 is a transparent background",
            min = 0,
            max = 100,
        )
        val EDGE_STYLE = enumKey(
            name = "edge_style",
            default = SubtitleEdgeStyle.SHADOW,
            label = "Edge style",
        )
    }

    val groups: List<ConfigGroup> = listOf(
        Home,
        Playback,
        Subtitles,
    )
}
