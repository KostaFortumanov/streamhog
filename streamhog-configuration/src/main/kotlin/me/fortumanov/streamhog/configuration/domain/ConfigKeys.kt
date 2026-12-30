package me.fortumanov.streamhog.configuration.domain

object ConfigKeys {

    object Metadata : ConfigGroup("metadata", "Metadata") {

        const val TMDB = "TMDB"
        const val OMDB = "OMDB"

        val TMDB_READ_ACCESS_TOKEN = key(
            name = "tmdb_read_access_token",
            type = ConfigType.PASSWORD,
            default = "",
            label = "TMDB read access token",
            description = "API read access token from themoviedb.org account settings",
        )
        val OMDB_API_KEY = key(
            name = "omdb_api_key",
            type = ConfigType.PASSWORD,
            default = "",
            label = "OMDb API key",
        )
        val PROVIDER_ORDER = orderKey(
            name = "provider_order",
            options = listOf(
                ConfigOption(
                    value = TMDB,
                    label = "TMDB",
                ),
                ConfigOption(
                    value = OMDB,
                    label = "OMDb",
                ),
            ),
            label = "Provider order",
            description = "Scans and refreshes take the metadata from the first provider that finds the item",
        )
        val COMBINE_OMDB_RATINGS = key(
            name = "combine_omdb_ratings",
            type = ConfigType.BOOLEAN,
            default = "true",
            label = "Combine OMDb ratings",
            description = "Add IMDb, Rotten Tomatoes and Metacritic ratings from OMDb to TMDB metadata",
        )
    }

    object OpenSubtitles : ConfigGroup("opensubtitles", "OpenSubtitles") {

        val API_KEY = key(
            name = "api_key",
            type = ConfigType.PASSWORD,
            default = "",
            label = "API key",
            description = "API consumer key from opensubtitles.com, used to search and download subtitles",
        )
        val USERNAME = key(
            name = "username",
            type = ConfigType.TEXT,
            default = "",
            label = "Username",
            description = "Optional opensubtitles.com account, logged in downloads have a higher daily limit",
        )
        val PASSWORD = key(
            name = "password",
            type = ConfigType.PASSWORD,
            default = "",
            label = "Password",
        )
    }

    object Library : ConfigGroup("library", "Library scanning") {

        val METADATA_DIRECTORY = key(
            name = "metadata_directory",
            type = ConfigType.TEXT,
            default = "./data/metadata",
            label = "Metadata directory",
            description = "Downloaded and uploaded images of movies, tv shows and people",
        )
        val IMAGE_REFRESH_DAYS = key(
            name = "image_refresh_days",
            type = ConfigType.INTEGER,
            default = "7",
            label = "Library image refresh days",
            description = "How often a library picks a new random backdrop as its image",
            min = 0,
        )
        val SCAN_THREADS = key(
            name = "scan_threads",
            type = ConfigType.INTEGER,
            default = "4",
            label = "Library scan threads",
            description = "How many files or tv shows are scanned in parallel",
            min = 1,
            max = 16,
        )
        val WATCH_FOR_CHANGES = key(
            name = "watch_for_changes",
            type = ConfigType.BOOLEAN,
            default = "true",
            label = "Watch library folders",
            description = """
                Scan added, changed and removed files as soon as they change,
                network shares may not report changes and rely on the scheduled scan
            """.trimIndent(),
        )
        val WATCH_DELAY_SECONDS = key(
            name = "watch_delay_seconds",
            type = ConfigType.INTEGER,
            default = "10",
            label = "Watch delay (seconds)",
            description = """
                How long a folder has to stay unchanged before it is scanned,
                so files that are still being copied aren't scanned too early
            """.trimIndent(),
            min = 1,
            max = 600,
        )
        val EXTRACT_THUMBNAILS = key(
            name = "extract_thumbnails",
            type = ConfigType.BOOLEAN,
            default = "true",
            label = "Extract thumbnails from videos",
            description = "Use a frame of the video for movies and episodes without images from the metadata providers",
        )
        val FFPROBE_PROBE_SIZE = key(
            name = "ffprobe_probe_size",
            type = ConfigType.TEXT,
            default = "",
            label = "ffprobe probe size",
            description = "-probesize passed to ffprobe, e.g. 5M, empty uses the ffprobe default",
        )
        val FFPROBE_ANALYZE_DURATION = key(
            name = "ffprobe_analyze_duration",
            type = ConfigType.TEXT,
            default = "",
            label = "ffprobe analyze duration",
            description = "-analyzeduration in microseconds passed to ffprobe, empty uses the ffprobe default",
        )
    }

    object Playback : ConfigGroup("playback", "Playback") {

        val SHORT_VIDEO_THRESHOLD_MINUTES = key(
            name = "short_video_threshold_minutes",
            type = ConfigType.INTEGER,
            default = "5",
            label = "Short video threshold (minutes)",
            description = "Videos shorter than this never show up in continue watching",
            min = 0,
        )
        val MIN_WATCHED_SECONDS = key(
            name = "min_watched_seconds",
            type = ConfigType.INTEGER,
            default = "30",
            label = "Minimum watched (seconds)",
            description = "Short videos are marked as watched after this much playback",
            min = 0,
        )
        val WATCH_THRESHOLD_FRACTION = key(
            name = "watch_threshold_fraction",
            type = ConfigType.DOUBLE,
            default = "0.05",
            label = "Watch threshold fraction",
            description = "Fraction at the start and end of a video that doesn't count as in progress, e.g. 0.05 is 5%",
            min = 0,
            max = 1,
        )
        val PROGRESS_REPORT_INTERVAL_SECONDS = key(
            name = "progress_report_interval_seconds",
            type = ConfigType.INTEGER,
            default = "10",
            label = "Progress report interval (seconds)",
            description = "How often the player saves the playback position",
            min = 1,
        )
    }

    object Transcoding : ConfigGroup("transcoding", "Transcoding") {

        val DIRECTORY = key(
            name = "directory",
            type = ConfigType.TEXT,
            default = "./data/transcode",
            label = "Transcoding directory",
            description = "Temporary segments of running transcode sessions",
        )
        val CACHE_DIRECTORY = key(
            name = "cache_directory",
            type = ConfigType.TEXT,
            default = "./data/cache",
            label = "Cache directory",
            description = "Extracted keyframes and converted subtitles, kept between transcode sessions",
        )
        val FFMPEG_PATH = key(
            name = "ffmpeg_path",
            type = ConfigType.TEXT,
            default = "ffmpeg",
            label = "ffmpeg path",
        )
        val FFPROBE_PATH = key(
            name = "ffprobe_path",
            type = ConfigType.TEXT,
            default = "ffprobe",
            label = "ffprobe path",
        )
        val SEGMENT_LENGTH_SECONDS = key(
            name = "segment_length_seconds",
            type = ConfigType.DOUBLE,
            default = "6",
            label = "Segment length (seconds)",
            min = 1,
        )
        val IDLE_TIMEOUT_MINUTES = key(
            name = "idle_timeout_minutes",
            type = ConfigType.INTEGER,
            default = "5",
            label = "Idle timeout (minutes)",
            description = "Transcode sessions without requests are stopped after this time",
            min = 1,
        )
        val RESTART_THRESHOLD_SECONDS = key(
            name = "restart_threshold_seconds",
            type = ConfigType.INTEGER,
            default = "10",
            label = "Restart threshold (seconds)",
            description = "Seeking further than the transcoder reaches in this time restarts it at the new position",
            min = 0,
        )
        val SEGMENT_TIMEOUT_SECONDS = key(
            name = "segment_timeout_seconds",
            type = ConfigType.INTEGER,
            default = "60",
            label = "Segment timeout (seconds)",
            min = 1,
        )
        val KEYFRAME_TIMEOUT_SECONDS = key(
            name = "keyframe_timeout_seconds",
            type = ConfigType.INTEGER,
            default = "60",
            label = "Keyframe extraction timeout on playback (seconds)",
            min = 1,
        )
        val MAX_CONCURRENT_JOBS = key(
            name = "max_concurrent_jobs",
            type = ConfigType.INTEGER,
            default = "2",
            label = "Max concurrent transcodes",
            min = 1,
        )
        val COPY_VIDEO_CODECS = key(
            name = "copy_video_codecs",
            type = ConfigType.LIST,
            default = """["h264"]""",
            label = "Copy video codecs",
            description = "Video codecs copied without re-encoding when the client supports them",
        )
        val COPY_AUDIO_CODECS = key(
            name = "copy_audio_codecs",
            type = ConfigType.LIST,
            default = """["aac","mp3"]""",
            label = "Copy audio codecs",
            description = "Audio codecs copied without re-encoding when the client supports them",
        )
    }

    object TranscodingVideo : ConfigGroup("transcoding_video", "Video transcoding") {

        val HARDWARE_ACCELERATION = enumKey(
            name = "hardware_acceleration",
            default = HardwareAcceleration.NONE,
            label = "Hardware acceleration",
            description = "None encodes with libx264 on the CPU. VAAPI keeps decoding, scaling, subtitle burn in " +
                    "and encoding on the GPU with h264_vaapi",
        )
        val VAAPI_DEVICE = key(
            name = "vaapi_device",
            type = ConfigType.TEXT,
            default = "/dev/dri/renderD128",
            label = "VAAPI device",
        )
        val HARDWARE_DECODE_CODECS = key(
            name = "hardware_decode_codecs",
            type = ConfigType.LIST,
            default = """["h264","hevc","vp9","av1","mpeg2video"]""",
            label = "Hardware decode codecs",
            description = "Codecs the GPU can decode, others are decoded in software and uploaded",
        )
        val QUALITY = key(
            name = "quality",
            type = ConfigType.INTEGER,
            default = "23",
            label = "Quality",
            description = "0 - 51, lower is better quality and bigger output. CRF for software encoding, QP for VAAPI",
            min = 0,
            max = 51,
        )
        val SOFTWARE_PRESET = enumKey(
            name = "software_preset",
            default = SoftwarePreset.VERYFAST,
            label = "Software preset",
            description = "libx264 speed, faster uses less CPU for a bigger output. Not used with hardware acceleration",
        )
        val EXTRA_ENCODER_ARGS = key(
            name = "extra_encoder_args",
            type = ConfigType.LIST,
            default = "[]",
            label = "Extra encoder arguments",
            description = "Appended after the generated encoder arguments, e.g. -tune film",
        )
        val MAX_HEIGHT = key(
            name = "max_height",
            type = ConfigType.INTEGER,
            default = "1080",
            label = "Max height",
            min = 144,
        )
        val TONE_MAPPING_MODE = enumKey(
            name = "tone_mapping_mode",
            default = ToneMappingMode.NONE,
            label = "Tone mapping",
            description = "Converts HDR to SDR when transcoding. VAAPI needs a driver with HDR support (Intel), " +
                    "libplacebo runs on Vulkan with or without hardware acceleration",
        )
        val TONE_MAPPING_ALGORITHM = key(
            name = "tone_mapping_algorithm",
            type = ConfigType.TEXT,
            default = "bt.2390",
            label = "Tone mapping algorithm",
            description = "libplacebo curve: bt.2390, bt.2446a, spline, hable, reinhard, mobius, ...",
        )
    }

    object TranscodingAudio : ConfigGroup("transcoding_audio", "Audio transcoding") {

        val ENCODER = key(
            name = "encoder",
            type = ConfigType.TEXT,
            default = "aac",
            label = "Encoder",
        )
        val BITRATE = key(
            name = "bitrate",
            type = ConfigType.TEXT,
            default = "192k",
            label = "Bitrate",
        )
        val MAX_CHANNELS = key(
            name = "max_channels",
            type = ConfigType.INTEGER,
            default = "2",
            label = "Max channels",
            min = 1,
        )
    }

    object Security : ConfigGroup("security", "Security") {

        val SECURE_AUTH_COOKIE = key(
            name = "secure_auth_cookie",
            type = ConfigType.BOOLEAN,
            default = "false",
            label = "Secure auth cookie",
            description = "Only send the auth cookie over HTTPS, enable when served behind TLS",
        )
    }

    val groups: List<ConfigGroup> = listOf(
        Metadata,
        OpenSubtitles,
        Library,
        Playback,
        Transcoding,
        TranscodingVideo,
        TranscodingAudio,
        Security,
    )
}
