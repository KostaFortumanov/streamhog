package me.fortumanov.streamhog.converter

import me.fortumanov.streamhog.library.domain.ActionTarget
import org.springframework.core.convert.converter.Converter
import org.springframework.stereotype.Component

@Component
class ActionTargetConverter : Converter<String, ActionTarget> {

    override fun convert(source: String): ActionTarget = ActionTarget.valueOf(source.uppercase())
}
