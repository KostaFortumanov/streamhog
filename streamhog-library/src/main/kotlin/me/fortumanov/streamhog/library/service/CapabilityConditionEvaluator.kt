package me.fortumanov.streamhog.library.service

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.playback.CodecCapability
import me.fortumanov.streamhog.library.domain.playback.CodecConditionContext
import org.springframework.expression.Expression
import org.springframework.expression.spel.standard.SpelExpressionParser
import org.springframework.expression.spel.support.SimpleEvaluationContext
import org.springframework.stereotype.Service
import java.util.concurrent.ConcurrentHashMap

@Service
class CapabilityConditionEvaluator {

    private val logger = loggerFor<CapabilityConditionEvaluator>()
    private val parser = SpelExpressionParser()
    private val expressions = ConcurrentHashMap<String, Expression>()

    fun isSupported(capabilities: List<CodecCapability>, context: CodecConditionContext): Boolean =
        capabilities
            .filter { it.codec.equals(context.codec, ignoreCase = true) }
            .any { capability -> capability.conditions.all { evaluate(it, context) } }

    fun evaluate(condition: String, root: CodecConditionContext): Boolean {
        if (condition.length > MAX_CONDITION_LENGTH) {
            logger.warn("Condition exceeds max length [{}]", condition.take(MAX_CONDITION_LENGTH))
            return false
        }

        return try {
            val context = SimpleEvaluationContext.forReadOnlyDataBinding().withRootObject(root).build()
            parse(condition).getValue(context, Boolean::class.java) == true
        } catch (e: Exception) {
            logger.warn("Failed evaluating condition [{}] with error [{}]", condition, e.message)
            false
        }
    }

    private fun parse(condition: String): Expression {
        if (expressions.size > MAX_CACHED_EXPRESSIONS) {
            expressions.clear()
        }
        return expressions.computeIfAbsent(condition, parser::parseExpression)
    }

    companion object {

        private const val MAX_CONDITION_LENGTH = 256
        private const val MAX_CACHED_EXPRESSIONS = 1000
    }
}
