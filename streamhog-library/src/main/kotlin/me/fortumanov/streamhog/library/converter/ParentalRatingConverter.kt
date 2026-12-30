package me.fortumanov.streamhog.library.converter

import jakarta.persistence.AttributeConverter
import jakarta.persistence.Converter
import me.fortumanov.streamhog.library.domain.ParentalRating

@Converter
class ParentalRatingConverter : AttributeConverter<ParentalRating, String> {

    override fun convertToDatabaseColumn(attribute: ParentalRating?): String? = attribute?.label

    override fun convertToEntityAttribute(dbData: String?): ParentalRating? = ParentalRating.fromLabel(dbData)
}
