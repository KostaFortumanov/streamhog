package me.fortumanov.streamhog.errors

import me.fortumanov.streamhog.commons.util.loggerFor
import me.fortumanov.streamhog.library.domain.SubtitleProviderException
import me.fortumanov.streamhog.library.domain.TaskAlreadyRunningException
import me.fortumanov.streamhog.library.transcode.SegmentRequestSupersededException
import me.fortumanov.streamhog.library.transcode.TranscodeFailedException
import me.fortumanov.streamhog.library.transcode.TranscodeLimitExceededException
import me.fortumanov.streamhog.library.transcode.TranscodeSessionClosedException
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

    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(IllegalArgumentException::class)
    fun onIllegalArgumentException(e: IllegalArgumentException): ErrorMessageResponse {
        logger.warn("Bad request [{}]", e.message)
        return ErrorMessageResponse(e.message ?: "Bad request")
    }

    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    @ExceptionHandler(TranscodeLimitExceededException::class)
    fun onTranscodeLimitExceededException(e: TranscodeLimitExceededException): ErrorMessageResponse {
        logger.warn("Transcode limit [{}]", e.message)
        return ErrorMessageResponse(e.message ?: "Transcode limit reached")
    }

    @ResponseStatus(HttpStatus.GONE)
    @ExceptionHandler(TranscodeSessionClosedException::class)
    fun onTranscodeSessionClosedException(e: TranscodeSessionClosedException): ErrorMessageResponse {
        logger.info("Transcode session closed [{}]", e.message)
        return ErrorMessageResponse(e.message ?: "Transcode session closed")
    }

    @ResponseStatus(HttpStatus.CONFLICT)
    @ExceptionHandler(SegmentRequestSupersededException::class)
    fun onSegmentRequestSupersededException(e: SegmentRequestSupersededException): ErrorMessageResponse {
        logger.debug("Segment request superseded [{}]", e.message)
        return ErrorMessageResponse(e.message ?: "Segment request superseded")
    }

    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    @ExceptionHandler(TranscodeFailedException::class)
    fun onTranscodeFailedException(e: TranscodeFailedException): ErrorMessageResponse {
        logger.error("Transcode failed [{}]", e.message)
        return ErrorMessageResponse(e.message ?: "Transcode failed")
    }

    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    @ExceptionHandler(SubtitleProviderException::class)
    fun onSubtitleProviderException(e: SubtitleProviderException): ErrorMessageResponse {
        logger.warn("Subtitle provider failed [{}]", e.message)
        return ErrorMessageResponse(e.message ?: "Subtitle provider failed")
    }

    @ResponseStatus(HttpStatus.CONFLICT)
    @ExceptionHandler(TaskAlreadyRunningException::class)
    fun onTaskAlreadyRunningException(e: TaskAlreadyRunningException): ErrorMessageResponse {
        logger.info("Task already running [{}]", e.message)
        return ErrorMessageResponse(e.message ?: "Task is already running")
    }
}
