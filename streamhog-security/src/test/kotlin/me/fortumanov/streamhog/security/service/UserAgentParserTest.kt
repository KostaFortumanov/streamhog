package me.fortumanov.streamhog.security.service

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class UserAgentParserTest : FunSpec({

    val parser = UserAgentParser()

    listOf(
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/141.0.0.0 Safari/537.36"
                to "Chrome on Linux",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:143.0) Gecko/20100101 Firefox/143.0"
                to "Firefox on Windows",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/141.0.0.0 Safari/537.36 Edg/141.0.0.0"
                to "Edge on Windows",
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.6 Safari/605.1.15"
                to "Safari on Mac OS X",
        "Mozilla/5.0 (iPhone; CPU iPhone OS 18_6 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.6 Mobile/15E148 Safari/604.1"
                to "Mobile Safari on iOS",
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/141.0.0.0 Mobile Safari/537.36"
                to "Chrome Mobile on Android",
        "curl/8.15.0" to "curl",
        "okhttp/4.12.0" to "okhttp",
    ).forEach { [userAgent, expected] ->
        test("should parse [$expected]") {
            parser.deviceName(userAgent) shouldBe expected
        }
    }

    test("should fall back to unknown device") {
        parser.deviceName(null) shouldBe "Unknown device"
        parser.deviceName(" ") shouldBe "Unknown device"
    }
})
