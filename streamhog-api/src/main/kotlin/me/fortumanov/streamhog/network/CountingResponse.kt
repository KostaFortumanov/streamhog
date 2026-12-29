package me.fortumanov.streamhog.network

import jakarta.servlet.ServletOutputStream
import jakarta.servlet.http.HttpServletResponse
import jakarta.servlet.http.HttpServletResponseWrapper

class CountingResponse(
    response: HttpServletResponse,
    private val onWritten: (Int) -> Unit,
) : HttpServletResponseWrapper(response) {

    private var countingStream: ServletOutputStream? = null

    override fun getOutputStream(): ServletOutputStream =
        countingStream ?: CountingOutputStream(super.getOutputStream(), onWritten).also { countingStream = it }
}
