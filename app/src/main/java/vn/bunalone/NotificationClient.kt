package vn.bunalone

import android.os.Handler
import android.os.Looper
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import okhttp3.Call
import okhttp3.Request

/** Minimal SSE client for GET /v1/notification/stream with Bearer auth. */
object NotificationClient {
    private val running = AtomicBoolean(false)
    private val main = Handler(Looper.getMainLooper())
    private var call: Call? = null
    private var thread: Thread? = null

    fun start(token: String?, onEvent: (NotificationEventDto) -> Unit) {
        if (token.isNullOrBlank()) return
        if (!running.compareAndSet(false, true)) return
        thread = Thread({
            while (running.get()) {
                try {
                    val request = Request.Builder()
                        .url(BASE_URL + "notification/stream")
                        .header("Authorization", "Bearer $token")
                        .header("Accept", "text/event-stream")
                        .build()
                    call = Net.client.newCall(request)
                    call!!.execute().use { response ->
                        if (!response.isSuccessful) throw IOException("SSE ${response.code}")
                        val reader = response.body!!.charStream().buffered()
                        var eventName = ""
                        var data = ""
                        while (running.get()) {
                            val line = reader.readLine() ?: break
                            when {
                                line.isEmpty() -> {
                                    if (data.isNotBlank()) {
                                        val event = Net.json.decodeFromString<NotificationEventDto>(data)
                                        main.post { onEvent(event) }
                                    }
                                    eventName = ""
                                    data = ""
                                }
                                line.startsWith("event:") -> eventName = line.removePrefix("event:").trim()
                                line.startsWith("data:") -> data = line.removePrefix("data:").trim()
                            }
                        }
                    }
                } catch (_: IOException) {
                    // Reconnect below unless stop() was called.
                } catch (_: Exception) {
                    // Ignore malformed events and reconnect.
                }
                if (running.get()) Thread.sleep(2000)
            }
        }, "notification-sse").apply { isDaemon = true; start() }
    }

    fun stop() {
        running.set(false)
        call?.cancel()
        thread?.interrupt()
        call = null
        thread = null
    }
}
