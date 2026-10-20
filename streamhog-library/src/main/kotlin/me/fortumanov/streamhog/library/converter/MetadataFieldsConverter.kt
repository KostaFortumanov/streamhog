package me.fortumanov.streamhog.library.converter

import jakarta.persistence.AttributeConverter
import jakarta.persistence.Converter
import me.fortumanov.streamhog.library.domain.MetadataField
import tools.jackson.databind.ObjectMapper
import tools.jackson.module.kotlin.readValue

@Converter
class MetadataFieldsConverter(val objectMapper: ObjectMapper) : AttributeConverter<Set<MetadataField>, String> {

    override fun convertToDatabaseColumn(attribute: Set<MetadataField>?): String = attribute?.let {
        objectMapper.writeValueAsString(it)
    } ?: "[]"

    override fun convertToEntityAttribute(dbData: String?): Set<MetadataField> = dbData?.let {
        objectMapper.readValue(it)
    } ?: emptySet()
}
