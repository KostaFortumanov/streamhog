package me.fortumanov.streamhog.library.converter

import jakarta.persistence.AttributeConverter
import jakarta.persistence.Converter
import me.fortumanov.streamhog.library.domain.external.ExternalIds
import tools.jackson.databind.ObjectMapper
import tools.jackson.module.kotlin.readValue

@Converter
class ExternalIdsConverter(val objectMapper: ObjectMapper) : AttributeConverter<ExternalIds, String> {

    override fun convertToDatabaseColumn(attribute: ExternalIds?): String = attribute?.let {
        objectMapper.writeValueAsString(it)
    } ?: "{}"

    override fun convertToEntityAttribute(dbData: String?): ExternalIds = dbData?.let {
        objectMapper.readValue(it)
    } ?: emptyMap()
}
