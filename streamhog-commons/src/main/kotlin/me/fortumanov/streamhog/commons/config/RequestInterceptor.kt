package me.fortumanov.streamhog.commons.config

import io.micrometer.common.util.StringUtils
import me.fortumanov.streamhog.commons.util.loggerFor
import org.springframework.http.HttpMethod
import org.springframework.http.HttpRequest
import org.springframework.http.MediaType
import org.springframework.http.client.ClientHttpRequestExecution
import org.springframework.http.client.ClientHttpRequestInterceptor
import org.springframework.http.client.ClientHttpResponse

class RequestInterceptor : ClientHttpRequestInterceptor {

    val logger = loggerFor<RequestInterceptor>()

    override fun intercept(
        request: HttpRequest,
        body: ByteArray,
        execution: ClientHttpRequestExecution,
    ): ClientHttpResponse {
        logger.info("{} -> [{}]", request.method, request.uri)
        if (request.method == HttpMethod.POST || request.method == HttpMethod.PUT) {
            logger.debug("Request content type [{}]", request.headers.contentType)
            if (request.headers.contentType != MediaType.APPLICATION_OCTET_STREAM) {
                logger.debug("Body [{}]", StringUtils.truncate(body.toString(Charsets.UTF_8), 500, "..."))
            }
        }

        return execution.execute(request, body)
    }
}
