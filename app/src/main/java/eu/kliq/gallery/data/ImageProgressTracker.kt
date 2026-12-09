package eu.kliq.gallery.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Interceptor
import okhttp3.Response
import okhttp3.ResponseBody
import okio.BufferedSource
import okio.ForwardingSource
import okio.buffer

data class ImageProgress(val bytesRead: Long, val contentLength: Long?) {
    val fraction: Float?
        get() = contentLength?.takeIf { it > 0L }?.let {
            (bytesRead.toFloat() / it).coerceIn(0f, 1f)
        }
}

class ImageProgressTracker {
    private val _progress = MutableStateFlow<Map<String, ImageProgress>>(emptyMap())
    val progress: StateFlow<Map<String, ImageProgress>> = _progress.asStateFlow()
    @Volatile private var enabled = true

    fun setEnabled(value: Boolean) {
        enabled = value
        if (!value) _progress.value = emptyMap()
    }

    fun networkInterceptor(): Interceptor = Interceptor { chain ->
        val response = chain.proceed(chain.request())
        val body = response.body ?: return@Interceptor response
        if (!enabled || !chain.request().url.encodedPath.endsWith(".jpg")) {
            return@Interceptor response
        }

        val url = chain.request().url.toString()
        val length = body.contentLength().takeIf { it > 0L }
        val trackedBody = object : ResponseBody() {
            private val trackedSource: BufferedSource = object : ForwardingSource(body.source()) {
                private var totalRead = 0L

                override fun read(sink: okio.Buffer, byteCount: Long): Long {
                    return try {
                        super.read(sink, byteCount).also { read ->
                            if (read == -1L) {
                                clear(url)
                            } else if (read > 0L) {
                                totalRead += read
                                _progress.value = _progress.value +
                                    (url to ImageProgress(totalRead, length))
                            }
                        }
                    } catch (error: Throwable) {
                        clear(url)
                        throw error
                    }
                }

                override fun close() {
                    try {
                        super.close()
                    } finally {
                        clear(url)
                    }
                }
            }.buffer()

            override fun contentType() = body.contentType()
            override fun contentLength() = body.contentLength()
            override fun source(): BufferedSource = trackedSource
        }
        response.newBuilder().body(trackedBody).build()
    }

    fun clear(url: String) {
        _progress.value = _progress.value - url
    }
}
