package me.fortumanov.streamhog.library.converter

import jakarta.persistence.AttributeConverter
import jakarta.persistence.Converter
import me.fortumanov.streamhog.library.domain.EpisodeOrder
import tools.jackson.databind.ObjectMapper
import tools.jackson.module.kotlin.readValue

@Converter
class EpisodeOrdersConverter(val objectMapper: ObjectMapper) : AttributeConverter<List<EpisodeOrder>, String> {

    override fun convertToDatabaseColumn(attribute: List<EpisodeOrder>?): String = attribute?.let {
        objectMapper.writeValueAsString(it)
    } ?: "[]"

    override fun convertToEntityAttribute(dbData: String?): List<EpisodeOrder> = dbData?.let {
        objectMapper.readValue(it)
    } ?: emptyList()
}
