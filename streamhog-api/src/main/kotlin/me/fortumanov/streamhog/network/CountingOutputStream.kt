package me.fortumanov.streamhog.network

import jakarta.servlet.ServletOutputStream
import jakarta.servlet.WriteListener

class CountingOutputStream(
    private val delegate: ServletOutputStream,
    private val onWritten: (Int) -> Unit,
) : ServletOutputStream() {

    override fun write(b: Int) {
        delegate.write(b)
        onWritten(1)
    }

    override fun write(b: ByteArray, off: Int, len: Int) {
        delegate.write(b, off, len)
        onWritten(len)
    }

    override fun flush() = delegate.flush()

    override fun close() = delegate.close()

    override fun isReady(): Boolean = delegate.isReady

    override fun setWriteListener(listener: WriteListener) = delegate.setWriteListener(listener)
}
