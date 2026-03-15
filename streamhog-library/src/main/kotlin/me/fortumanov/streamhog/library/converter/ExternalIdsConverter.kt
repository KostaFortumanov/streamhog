package me.fortumanov.streamhog.library.converter

import jakarta.persistence.AttributeConverter
import jakarta.persistence.Converter
import me.fortumanov.streamhog.library.domain.ExternalIdType
import tools.jackson.databind.ObjectMapper
import tools.jackson.module.kotlin.readValue

@Converter
class ExternalIdsConverter(val objectMapper: ObjectMapper) : AttributeConverter<Map<ExternalIdType, String>, String> {

    override fun convertToDatabaseColumn(attribute: Map<ExternalIdType, String>?): String = attribute?.let {
        objectMapper.writeValueAsString(it)
    } ?: "{}"

    override fun convertToEntityAttribute(dbData: String?): Map<ExternalIdType, String> = dbData?.let {
        objectMapper.readValue(it)
    } ?: emptyMap()
}
