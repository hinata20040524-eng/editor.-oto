package com.nexus.animation

import android.content.Context
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.Executors

data class NexusBridgeCommand(
    val payload: JSONObject,
    val result: CompletableDeferred<JSONObject> = CompletableDeferred()
)

object NexusCommandBus {
    val commands = Channel<NexusBridgeCommand>(Channel.UNLIMITED)
}

class NexusCommandBridge(context: Context) {
    private val appContext = context.applicationContext
    private val executor = Executors.newCachedThreadPool()
    @Volatile private var server: ServerSocket? = null
    @Volatile private var lastError: String? = null
    val token: String

    init {
        val prefs = appContext.getSharedPreferences("nexus_bridge", Context.MODE_PRIVATE)
        token = prefs.getString("token_v3", null) ?: UUID.randomUUID().toString().also {
            prefs.edit().putString("token_v3", it).apply()
        }
    }

    @Synchronized
    fun start() {
        if (server?.isClosed == false) return
        lastError = null
        executor.execute {
            try {
                val socketServer = ServerSocket(8765, 16, java.net.InetAddress.getByName("127.0.0.1"))
                server = socketServer
                lastError = null
                while (!socketServer.isClosed) {
                    val client = socketServer.accept()
                    executor.execute { handle(client) }
                }
            } catch (e: Exception) {
                lastError = e.message ?: e.javaClass.simpleName
                try { server?.close() } catch (_: Exception) { }
                server = null
            }
        }
    }

    private fun handle(socket: Socket) {
        socket.use { client ->
            try {
                client.soTimeout = 5000
                val input = client.getInputStream()
                val headerBytes = ByteArrayOutputStream()
                var matched = 0
                val terminator = byteArrayOf(13, 10, 13, 10)
                while (headerBytes.size() < 16384 && matched < 4) {
                    val value = input.read()
                    if (value < 0) break
                    headerBytes.write(value)
                    matched = when {
                        value == (terminator[matched].toInt() and 0xff) -> matched + 1
                        value == 13 -> 1
                        else -> 0
                    }
                }
                if (matched != 4) {
                    respond(client, 400, JSONObject().put("error", "incomplete_headers").toString())
                    return
                }
                val headerText = headerBytes.toString(Charsets.ISO_8859_1.name())
                val lines = headerText.split("\r\n")
                val parts = lines.firstOrNull()?.split(" ") ?: emptyList()
                if (parts.size < 2) {
                    respond(client, 400, JSONObject().put("error", "invalid_request_line").toString())
                    return
                }
                val method = parts[0]
                val path = parts[1]
                var contentLength = 0
                var authorization = ""
                for (line in lines.drop(1)) {
                    if (line.startsWith("Content-Length:", true)) {
                        contentLength = line.substringAfter(":").trim().toIntOrNull() ?: 0
                    }
                    if (line.startsWith("Authorization:", true)) {
                        authorization = line.substringAfter(":").trim()
                    }
                }
                if (method == "GET" && path == "/health") {
                    val active = server?.isBound == true && server?.isClosed == false
                    val health = JSONObject()
                        .put("status", if (active) "online" else "offline")
                        .put("service", "NEXUS Android Bridge")
                        .put("bind", "127.0.0.1")
                        .put("port", 8765)
                    lastError?.let { health.put("error", it) }
                    respond(client, if (active) 200 else 503, health.toString())
                    return
                }
                if (authorization != "Bearer $token") {
                    respond(client, 401, JSONObject().put("error", "unauthorized").toString())
                    return
                }
                if (method != "POST" || path != "/command") {
                    respond(client, 404, JSONObject().put("error", "not_found").toString())
                    return
                }
                if (contentLength !in 1..16384) {
                    respond(client, 400, JSONObject().put("error", "invalid_content_length").toString())
                    return
                }
                val bodyBytes = ByteArray(contentLength)
                var offset = 0
                while (offset < contentLength) {
                    val count = input.read(bodyBytes, offset, contentLength - offset)
                    if (count < 0) break
                    offset += count
                }
                if (offset != contentLength) {
                    respond(client, 400, JSONObject().put("error", "incomplete_body").toString())
                    return
                }
                val payload = JSONObject(String(bodyBytes, Charsets.UTF_8))
                val command = NexusBridgeCommand(payload)
                runBlocking {
                    withTimeout(4000) { NexusCommandBus.commands.send(command) }
                    val result = withTimeout(5000) { command.result.await() }
                    respond(client, 200, result.toString())
                }
            } catch (e: Exception) {
                try {
                    respond(client, 500, JSONObject().put("error", e.message ?: "bridge_error").toString())
                } catch (_: Exception) { }
            }
        }
    }

    private fun respond(socket: Socket, status: Int, body: String) {
        val phrase = when (status) {
            200 -> "OK"
            400 -> "Bad Request"
            401 -> "Unauthorized"
            404 -> "Not Found"
            503 -> "Service Unavailable"
            else -> "Internal Server Error"
        }
        val bytes = body.toByteArray(Charsets.UTF_8)
        val header = "HTTP/1.1 $status $phrase\r\nContent-Type: application/json; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
        val output = socket.getOutputStream()
        output.write(header.toByteArray(Charsets.UTF_8))
        output.write(bytes)
        output.flush()
    }
}

object NexusBridgeRuntime { @Volatile var token: String = "" }
