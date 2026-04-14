package me.fortumanov.streamhog.converter

import me.fortumanov.streamhog.library.domain.ImageType
import org.springframework.core.convert.converter.Converter
import org.springframework.stereotype.Component

@Component
class ImageTypeConverter : Converter<String, ImageType> {

    override fun convert(source: String): ImageType = ImageType.valueOf(source.uppercase())
}
