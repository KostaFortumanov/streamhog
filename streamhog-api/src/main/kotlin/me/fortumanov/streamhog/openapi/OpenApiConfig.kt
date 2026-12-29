package me.fortumanov.streamhog.openapi

import io.swagger.v3.core.converter.AnnotatedType
import io.swagger.v3.core.converter.ModelConverters
import io.swagger.v3.oas.models.media.StringSchema
import me.fortumanov.streamhog.library.domain.StatisticsGrouping
import me.fortumanov.streamhog.library.domain.StatisticsPeriod
import me.fortumanov.streamhog.websocket.LiveMessage
import org.springdoc.core.customizers.OpenApiCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import kotlin.enums.EnumEntries

@Configuration
class OpenApiConfig {

    /** Types the web client needs that aren't in the docs by themselves: websocket messages, and enums, which are inlined. */
    @Bean
    fun clientSchemas() = OpenApiCustomizer { openApi ->
        ModelConverters.getInstance(true).readAll(AnnotatedType(LiveMessage::class.java))
            .filterKeys { it !in openApi.components.schemas }
            .forEach(openApi.components::addSchemas)
        openApi.components.addSchemas("StatisticsPeriod", enumSchema(StatisticsPeriod.entries))
        openApi.components.addSchemas("StatisticsGrouping", enumSchema(StatisticsGrouping.entries))
    }

    private fun enumSchema(entries: EnumEntries<*>) = StringSchema().apply {
        types = setOf("string")
        entries.forEach { addEnumItem(it.name) }
    }
}
