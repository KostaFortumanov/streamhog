package me.fortumanov.streamhog.library.converter

import jakarta.persistence.AttributeConverter
import jakarta.persistence.Converter
import me.fortumanov.streamhog.library.domain.ExternalRatings
import tools.jackson.databind.ObjectMapper
import tools.jackson.module.kotlin.readValue

@Converter
class ExternalRatingsConverter(val objectMapper: ObjectMapper) : AttributeConverter<ExternalRatings, String> {

    override fun convertToDatabaseColumn(attribute: ExternalRatings?): String = attribute?.let {
        objectMapper.writeValueAsString(it)
    } ?: "{}"

    override fun convertToEntityAttribute(dbData: String?): ExternalRatings = dbData?.let {
        objectMapper.readValue(it)
    } ?: emptyMap()
}
