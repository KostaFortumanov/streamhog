package me.fortumanov.streamhog.openapi

import io.swagger.v3.core.converter.AnnotatedType
import io.swagger.v3.core.converter.ModelConverters
import io.swagger.v3.core.jackson.ModelResolver
import me.fortumanov.streamhog.websocket.LiveMessage
import org.springdoc.core.customizers.OpenApiCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class OpenApiConfig {

    init {
        // Named enum schemas, so the client generates one type per enum instead of repeating the values inline
        ModelResolver.enumsAsRef = true
    }

    /** Websocket messages aren't in the docs by themselves, but the web client needs their types. */
    @Bean
    fun clientSchemas() = OpenApiCustomizer { openApi ->
        ModelConverters.getInstance(true).readAll(AnnotatedType(LiveMessage::class.java))
            .filterKeys { it !in openApi.components.schemas }
            .forEach(openApi.components::addSchemas)
    }
}
