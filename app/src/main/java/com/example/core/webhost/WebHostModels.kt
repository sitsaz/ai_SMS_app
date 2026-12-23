package com.example.core.webhost

import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap

data class WebHostStatus(
    val isRunning: Boolean = false,
    val port: Int = 4040,
    val allowLan: Boolean = true,
    val urls: List<String> = emptyList(),
    val activeRequests: Int = 0,
    val startedAtMs: Long = 0L,
    val lastError: String? = null
)

data class HttpRequest(
    val method: String,
    val path: String,
    val queryParams: Map<String, String>,
    val headers: Map<String, String>,
    val body: String,
    val clientIp: String
) {
    fun header(name: String): String? = headers[name.lowercase()]

    fun bearerToken(): String? {
        val auth = header("authorization")?.trim().orEmpty()
        if (auth.startsWith("Bearer ", ignoreCase = true)) {
            return auth.substring(7).trim().takeIf { it.isNotEmpty() }
        }
        return header("x-auth-token")?.trim()?.takeIf { it.isNotEmpty() }
    }
}

data class HttpResponse(
    val statusCode: Int,
    val statusText: String,
    val contentType: String,
    val bodyBytes: ByteArray,
    val extraHeaders: Map<String, String> = emptyMap()
) {
    companion object {
        fun json(statusCode: Int, jsonBody: String, statusText: String = defaultReason(statusCode)): HttpResponse =
            HttpResponse(
                statusCode = statusCode,
                statusText = statusText,
                contentType = "application/json; charset=utf-8",
                bodyBytes = jsonBody.toByteArray(StandardCharsets.UTF_8),
                extraHeaders = mapOf(
                    "Cache-Control" to "no-store",
                    "X-Content-Type-Options" to "nosniff"
                )
            )

        fun html(htmlBody: String): HttpResponse =
            HttpResponse(
                statusCode = 200,
                statusText = "OK",
                contentType = "text/html; charset=utf-8",
                bodyBytes = htmlBody.toByteArray(StandardCharsets.UTF_8),
                extraHeaders = mapOf(
                    "Cache-Control" to "no-cache",
                    "X-Content-Type-Options" to "nosniff",
                    "Referrer-Policy" to "no-referrer",
                    "X-Frame-Options" to "DENY",
                    "Content-Security-Policy" to "default-src 'self'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; img-src 'self' data:; connect-src 'self'; frame-ancestors 'none'; base-uri 'none';"
                )
            )

        fun text(statusCode: Int, textBody: String, fileName: String? = null): HttpResponse {
            val headers = mutableMapOf(
                "Cache-Control" to "no-store",
                "X-Content-Type-Options" to "nosniff"
            )
            if (!fileName.isNullOrBlank()) {
                val safeName = fileName.replace(Regex("""[^A-Za-z0-9._-]"""), "_")
                headers["Content-Disposition"] = "attachment; filename=\"$safeName\""
            }
            return HttpResponse(
                statusCode = statusCode,
                statusText = defaultReason(statusCode),
                contentType = "text/plain; charset=utf-8",
                bodyBytes = textBody.toByteArray(StandardCharsets.UTF_8),
                extraHeaders = headers
            )
        }

        fun defaultReason(code: Int): String = when (code) {
            200 -> "OK"
            201 -> "Created"
            204 -> "No Content"
            400 -> "Bad Request"
            401 -> "Unauthorized"
            403 -> "Forbidden"
            404 -> "Not Found"
            405 -> "Method Not Allowed"
            413 -> "Payload Too Large"
            429 -> "Too Many Requests"
            500 -> "Internal Server Error"
            else -> "OK"
        }
    }
}

object WebHostUtils {
    const val DEFAULT_PORT = 4040
    const val MIN_PORT = 1024
    const val MAX_PORT = 65535
    const val MAX_BODY_BYTES = 6_291_456 // 6 MB cap (allows base64-encoded .xlsx uploads up to ~4 MB)
    private const val MAX_HEADER_BYTES = 32_768
    private val secureRandom = SecureRandom()

    fun isValidPort(port: Int): Boolean = port in MIN_PORT..MAX_PORT

    fun isValidPin(pin: String): Boolean {
        val clean = pin.trim()
        return clean.length in 4..24
    }

    fun generateSecurePin(digits: Int = 6): String {
        val len = digits.coerceIn(6, 12)
        return buildString(len) {
            repeat(len) { append(secureRandom.nextInt(10)) }
        }
    }

    fun generateSessionToken(): String {
        val bytes = ByteArray(32)
        secureRandom.nextBytes(bytes)
        val hex = StringBuilder(64)
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            hex.append(Character.forDigit(v ushr 4, 16))
            hex.append(Character.forDigit(v and 0x0F, 16))
        }
        return hex.toString()
    }

    fun constantTimeEquals(a: String, b: String): Boolean {
        val aBytes = a.toByteArray(StandardCharsets.UTF_8)
        val bBytes = b.toByteArray(StandardCharsets.UTF_8)
        return MessageDigest.isEqual(aBytes, bBytes)
    }

    fun getLocalIpv4Addresses(): List<String> = runCatching {
        val result = mutableListOf<String>()
        val interfaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
        while (interfaces.hasMoreElements()) {
            val nif = interfaces.nextElement()
            if (!nif.isUp || nif.isLoopback || nif.isVirtual) continue
            val addrs = nif.inetAddresses
            while (addrs.hasMoreElements()) {
                val addr = addrs.nextElement()
                if (addr is Inet4Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress) {
                    val host = addr.hostAddress ?: continue
                    if (host.isNotBlank()) result.add(host)
                }
            }
        }
        result.distinct().sortedBy { ip ->
            when {
                ip.startsWith("192.168.") -> 0
                ip.startsWith("10.") -> 1
                ip.startsWith("172.") -> 2
                else -> 3
            }
        }
    }.getOrDefault(emptyList())

    fun buildAccessUrls(port: Int, allowLan: Boolean, lanIps: List<String> = getLocalIpv4Addresses()): List<String> {
        val safePort = port.coerceIn(MIN_PORT, MAX_PORT)
        val urls = mutableListOf<String>()
        if (allowLan) {
            lanIps.forEach { ip -> urls.add("http://$ip:$safePort") }
        }
        urls.add("http://127.0.0.1:$safePort")
        return urls.distinct()
    }

    fun parseQueryParams(rawQuery: String): Map<String, String> {
        if (rawQuery.isBlank()) return emptyMap()
        val map = LinkedHashMap<String, String>()
        for (pair in rawQuery.split('&')) {
            if (pair.isBlank()) continue
            val eqIdx = pair.indexOf('=')
            val rawKey = if (eqIdx >= 0) pair.substring(0, eqIdx) else pair
            val rawVal = if (eqIdx >= 0) pair.substring(eqIdx + 1) else ""
            val key = runCatching { URLDecoder.decode(rawKey, "UTF-8") }.getOrDefault(rawKey)
            val value = runCatching { URLDecoder.decode(rawVal, "UTF-8") }.getOrDefault(rawVal)
            if (key.isNotEmpty()) map[key] = value
        }
        return map
    }

    fun parseHttpRequest(input: InputStream, clientIp: String): HttpRequest? {
        val buffered = input as? BufferedInputStream ?: BufferedInputStream(input, 8192)
        val headerBuf = ByteArrayOutputStream()
        var state = 0
        var totalHeaderBytes = 0
        while (totalHeaderBytes < MAX_HEADER_BYTES) {
            val b = buffered.read()
            if (b == -1) {
                if (headerBuf.size() == 0) return null
                break
            }
            totalHeaderBytes++
            headerBuf.write(b)
            state = when (state) {
                0 -> if (b == '\r'.code) 1 else if (b == '\n'.code) 3 else 0
                1 -> if (b == '\n'.code) 2 else if (b == '\r'.code) 1 else 0
                2 -> if (b == '\r'.code) 3 else if (b == '\n'.code) 4 else 0
                3 -> if (b == '\n'.code) 4 else 0
                else -> 0
            }
            if (state == 4) break
        }
        if (totalHeaderBytes >= MAX_HEADER_BYTES) return null

        val headerText = headerBuf.toString(StandardCharsets.ISO_8859_1.name())
        val lines = headerText.split(Regex("""\r?\n""")).filter { it.isNotEmpty() }
        if (lines.isEmpty()) return null

        val requestParts = lines.first().split(' ')
        if (requestParts.size < 2) return null
        val method = requestParts[0].trim().uppercase()
        val rawTarget = requestParts[1].trim()
        val qIdx = rawTarget.indexOf('?')
        val rawPath = if (qIdx >= 0) rawTarget.substring(0, qIdx) else rawTarget
        val rawQuery = if (qIdx >= 0) rawTarget.substring(qIdx + 1) else ""

        val headers = LinkedHashMap<String, String>()
        for (i in 1 until lines.size) {
            val line = lines[i]
            val colon = line.indexOf(':')
            if (colon > 0) {
                val key = line.substring(0, colon).trim().lowercase()
                val value = line.substring(colon + 1).trim()
                headers[key] = value
            }
        }

        val contentLength = headers["content-length"]?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        if (contentLength > MAX_BODY_BYTES) {
            throw IllegalArgumentException("Payload too large")
        }

        val body = if (contentLength > 0) {
            val bodyBytes = ByteArray(contentLength)
            var offset = 0
            while (offset < contentLength) {
                val read = buffered.read(bodyBytes, offset, contentLength - offset)
                if (read == -1) break
                offset += read
            }
            String(bodyBytes, 0, offset, StandardCharsets.UTF_8)
        } else {
            ""
        }

        return HttpRequest(
            method = method,
            path = rawPath.ifBlank { "/" },
            queryParams = parseQueryParams(rawQuery),
            headers = headers,
            body = body,
            clientIp = clientIp
        )
    }

    fun writeHttpResponse(output: OutputStream, response: HttpResponse) {
        val sb = StringBuilder()
        sb.append("HTTP/1.1 ").append(response.statusCode).append(' ').append(response.statusText).append("\r\n")
        sb.append("Content-Type: ").append(response.contentType).append("\r\n")
        sb.append("Content-Length: ").append(response.bodyBytes.size).append("\r\n")
        sb.append("Connection: close\r\n")
        response.extraHeaders.forEach { (k, v) ->
            sb.append(k).append(": ").append(v).append("\r\n")
        }
        sb.append("\r\n")
        output.write(sb.toString().toByteArray(StandardCharsets.ISO_8859_1))
        if (response.bodyBytes.isNotEmpty()) {
            output.write(response.bodyBytes)
        }
        output.flush()
    }
}

class WebHostAuthManager(
    private val sessionTtlMs: Long = 12 * 60 * 60 * 1000L,
    private val maxFailuresBeforeLockout: Int = 5,
    private val lockoutDurationMs: Long = 30_000L
) {
    private data class FailureRecord(val count: Int, val lockedUntilMs: Long)

    private val sessions = ConcurrentHashMap<String, Long>()
    private val failuresByIp = ConcurrentHashMap<String, FailureRecord>()

    @Volatile
    private var activePin: String = ""

    fun configurePin(pin: String) {
        val clean = pin.trim()
        if (clean != activePin) {
            activePin = clean
            sessions.clear()
        }
    }

    fun getCurrentPin(): String = activePin

    fun isLockedOut(clientIp: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val rec = failuresByIp[clientIp] ?: return false
        if (rec.lockedUntilMs > nowMs) return true
        if (rec.lockedUntilMs > 0L && rec.lockedUntilMs <= nowMs) {
            failuresByIp.remove(clientIp)
        }
        return false
    }

    fun verifyPinAndCreateSession(
        candidatePin: String,
        clientIp: String,
        nowMs: Long = System.currentTimeMillis()
    ): String? {
        if (isLockedOut(clientIp, nowMs)) return null
        val expected = activePin
        if (expected.isEmpty() || !WebHostUtils.constantTimeEquals(candidatePin.trim(), expected)) {
            val prev = failuresByIp[clientIp]
            val nextCount = (prev?.count ?: 0) + 1
            val lockUntil = if (nextCount >= maxFailuresBeforeLockout) nowMs + lockoutDurationMs else 0L
            failuresByIp[clientIp] = FailureRecord(nextCount, lockUntil)
            return null
        }
        failuresByIp.remove(clientIp)
        pruneExpired(nowMs)
        val token = WebHostUtils.generateSessionToken()
        sessions[token] = nowMs
        return token
    }

    fun isValidSession(token: String?, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (token.isNullOrBlank()) return false
        val createdAt = sessions[token] ?: return false
        if (nowMs - createdAt > sessionTtlMs) {
            sessions.remove(token)
            return false
        }
        return true
    }

    fun revokeSession(token: String?) {
        if (!token.isNullOrBlank()) sessions.remove(token)
    }

    fun clearAll() {
        sessions.clear()
        failuresByIp.clear()
    }

    private fun pruneExpired(nowMs: Long) {
        val it = sessions.entries.iterator()
        while (it.hasNext()) {
            val entry = it.next()
            if (nowMs - entry.value > sessionTtlMs) it.remove()
        }
    }
}
