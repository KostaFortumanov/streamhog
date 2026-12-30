package me.fortumanov.streamhog.security.converter

import jakarta.persistence.AttributeConverter
import jakarta.persistence.Converter
import me.fortumanov.streamhog.security.domain.UserPermission
import tools.jackson.databind.ObjectMapper
import tools.jackson.module.kotlin.readValue

@Converter
class UserPermissionsConverter(val objectMapper: ObjectMapper) : AttributeConverter<Set<UserPermission>, String> {

    override fun convertToDatabaseColumn(attribute: Set<UserPermission>?): String = attribute?.let {
        objectMapper.writeValueAsString(it)
    } ?: "[]"

    override fun convertToEntityAttribute(dbData: String?): Set<UserPermission> = dbData?.let {
        objectMapper.readValue(it)
    } ?: emptySet()
}
