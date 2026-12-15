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

        val AUTOPLAY_ENABLED = key(
            name = "autoplay_enabled",
            type = ConfigType.BOOLEAN,
            default = "true",
            label = "Autoplay next episode",
            description = "Start the next episode when one ends",
        )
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
        val IDLE_CHECK_ENABLED = key(
            name = "idle_check_enabled",
            type = ConfigType.BOOLEAN,
            default = "false",
            label = "Ask if you're still watching",
            description = "Pause when nobody has pressed a key, clicked or tapped for the time or episodes below, whichever comes first",
        )
        val IDLE_CHECK_MINUTES = key(
            name = "idle_check_minutes",
            type = ConfigType.INTEGER,
            default = "90",
            label = "Ask after (minutes)",
            description = "Only time spent playing counts",
            min = 1,
            max = 600,
        )
        val IDLE_CHECK_EPISODES = key(
            name = "idle_check_episodes",
            type = ConfigType.INTEGER,
            default = "3",
            label = "Ask after (episodes)",
            description = "Episodes played back to back",
            min = 1,
            max = 50,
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
