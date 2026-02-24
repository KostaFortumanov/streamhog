package me.fortumanov.streamhog.security.service

import org.springframework.stereotype.Service
import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.io.encoding.Base64

@Service
class TokenService {

    private val secureRandom = SecureRandom()
    private val messageDigest: MessageDigest = MessageDigest.getInstance("SHA-256")

    fun generateToken(): String {
        val bytes = ByteArray(20)
        secureRandom.nextBytes(bytes)
        return Base64.UrlSafe
            .withPadding(Base64.PaddingOption.ABSENT)
            .encode(bytes)
    }

    fun hashSHA256(input: String): String =
        messageDigest.digest(input.toByteArray()).joinToString("") {
            "%02x".format(it)
        }
}
