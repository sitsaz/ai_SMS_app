package com.example.core.webhost

import android.content.Context
import com.example.AppContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicInteger

class LocalWebHostServer(
    context: Context,
    container: AppContainer
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val authManager = WebHostAuthManager()
    private val activeRequestsCounter = AtomicInteger(0)

    private val _status = MutableStateFlow(WebHostStatus())
    val status: StateFlow<WebHostStatus> = _status.asStateFlow()

    private val api = LocalWebHostApi(
        context = appContext,
        container = container,
        authManager = authManager,
        serverStatusProvider = { _status.value }
    )

    @Volatile
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    @Synchronized
    fun start(port: Int, allowLan: Boolean, pin: String): Result<WebHostStatus> {
        if (!WebHostUtils.isValidPort(port)) {
            val err = "Invalid port ($port). Choose 1024–65535."
            _status.update { it.copy(lastError = err) }
            return Result.failure(IllegalArgumentException(err))
        }
        if (!WebHostUtils.isValidPin(pin)) {
            val err = "Access PIN must be 4–24 characters."
            _status.update { it.copy(lastError = err) }
            return Result.failure(IllegalArgumentException(err))
        }

        // Restart cleanly if already running
        stopInternal(clearError = true)
        authManager.configurePin(pin)

        return try {
            val bindAddress = if (allowLan) {
                InetAddress.getByName("0.0.0.0")
            } else {
                InetAddress.getByName("127.0.0.1")
            }
            val socket = ServerSocket(port, 32, bindAddress).apply {
                reuseAddress = true
            }
            serverSocket = socket
            val urls = WebHostUtils.buildAccessUrls(port, allowLan)
            val newStatus = WebHostStatus(
                isRunning = true,
                port = port,
                allowLan = allowLan,
                urls = urls,
                activeRequests = 0,
                startedAtMs = System.currentTimeMillis(),
                lastError = null
            )
            _status.value = newStatus

            acceptJob = scope.launch {
                while (socket == serverSocket && !socket.isClosed) {
                    val client = try {
                        socket.accept()
                    } catch (_: Exception) {
                        break
                    }
                    launch {
                        handleClient(client)
                    }
                }
            }
            Result.success(newStatus)
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: "Failed to start local server on port $port"
            _status.value = WebHostStatus(
                isRunning = false,
                port = port,
                allowLan = allowLan,
                urls = emptyList(),
                lastError = msg
            )
            Result.failure(e)
        }
    }

    @Synchronized
    fun updatePin(newPin: String) {
        if (WebHostUtils.isValidPin(newPin)) {
            authManager.configurePin(newPin)
        }
    }

    @Synchronized
    fun stop() {
        stopInternal(clearError = true)
    }

    fun refreshUrls() {
        _status.update { cur ->
            if (!cur.isRunning) cur
            else cur.copy(urls = WebHostUtils.buildAccessUrls(cur.port, cur.allowLan))
        }
    }

    private fun stopInternal(clearError: Boolean) {
        val prevSocket = serverSocket
        serverSocket = null
        acceptJob?.cancel()
        acceptJob = null
        runCatching { prevSocket?.close() }
        authManager.clearAll()
        activeRequestsCounter.set(0)
        _status.update { cur ->
            cur.copy(
                isRunning = false,
                urls = emptyList(),
                activeRequests = 0,
                startedAtMs = 0L,
                lastError = if (clearError) null else cur.lastError
            )
        }
    }

    private suspend fun handleClient(socket: Socket) = withContext(Dispatchers.IO) {
        val count = activeRequestsCounter.incrementAndGet()
        _status.update { if (it.isRunning) it.copy(activeRequests = count) else it }
        try {
            socket.soTimeout = 15_000
            val clientIp = socket.inetAddress?.hostAddress ?: "unknown"
            val request = try {
                WebHostUtils.parseHttpRequest(socket.getInputStream(), clientIp)
            } catch (_: IllegalArgumentException) {
                WebHostUtils.writeHttpResponse(
                    socket.getOutputStream(),
                    HttpResponse.json(413, """{"error":"Payload too large (max 1 MB)"}""")
                )
                return@withContext
            } ?: return@withContext

            val response = api.handle(request)
            WebHostUtils.writeHttpResponse(socket.getOutputStream(), response)
        } catch (_: CancellationException) {
            // Shutting down
        } catch (_: Exception) {
            runCatching {
                WebHostUtils.writeHttpResponse(
                    socket.getOutputStream(),
                    HttpResponse.json(500, """{"error":"Connection error"}""")
                )
            }
        } finally {
            runCatching { socket.close() }
            val next = activeRequestsCounter.decrementAndGet().coerceAtLeast(0)
            _status.update { if (it.isRunning) it.copy(activeRequests = next) else it }
        }
    }
}
