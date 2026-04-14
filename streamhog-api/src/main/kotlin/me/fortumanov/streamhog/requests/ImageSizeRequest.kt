package me.fortumanov.streamhog.requests

import jakarta.validation.constraints.Min
import org.springframework.web.bind.annotation.RequestParam

data class ImageSizeRequest(
    @RequestParam
    @Min(1)
    val width: Int?,

    @RequestParam
    @Min(1)
    val height: Int?,
)
