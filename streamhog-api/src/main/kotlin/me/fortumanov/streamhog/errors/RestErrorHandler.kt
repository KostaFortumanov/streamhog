package me.fortumanov.streamhog.errors

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.responses.ErrorMessageResponse
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.ControllerAdvice
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.ResponseBody
import org.springframework.web.bind.annotation.ResponseStatus

@ResponseBody
@ControllerAdvice
class RestErrorHandler {

    val logger = loggerFor<RestErrorHandler>()

    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ExceptionHandler(NotFoundException::class)
    fun onNotFoundException(e: NotFoundException): ErrorMessageResponse {
        logger.warn("Not found [{}]", e.message, e)
        return ErrorMessageResponse(e.message ?: "Not found")
    }
}
