package com.example.utils

import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import kotlin.random.Random

enum class UsbSyncConflictPolicy(val key: String, val label: String, val description: String) {
    SMART_MERGE(
        key = "SMART",
        label = "ادغام هوشمند",
        description = "رکوردهای جدید هر دو دستگاه حفظ می‌شوند و در موارد مشترک نسخه جدیدتر جایگزین می‌شود"
    ),
    PREFER_WINDOWS(
        key = "PREFER_WINDOWS",
        label = "اولویت با ویندوز",
        description = "در موارد مشترک، اطلاعات نسخه ویندوز جایگزین نسخه اندروید می‌شود"
    ),
    PREFER_ANDROID(
        key = "PREFER_ANDROID",
        label = "اولویت با اندروید",
        description = "در موارد مشترک، اطلاعات فعلی گوشی حفظ شده و فقط موارد جدید از ویندوز اضافه می‌شوند"
    );

    companion object {
        fun fromKey(key: String?): UsbSyncConflictPolicy {
            return when (key?.trim()?.uppercase()) {
                "SMART", "MERGE_LATEST" -> SMART_MERGE
                "PREFER_WINDOWS", "WINDOWS_WINS" -> PREFER_WINDOWS
                "PREFER_ANDROID", "ANDROID_WINS" -> PREFER_ANDROID
                else -> entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: SMART_MERGE
            }
        }
    }
}

data class UsbSyncReport(
    val timestamp: Long = System.currentTimeMillis(),
    val sourceDevice: String = "نسخه ویندوز",
    val branchesProcessed: Int = 0,
    val branchesAdded: Int = 0,
    val branchesCreated: Int = branchesAdded,
    val branchesMatched: Int = (branchesProcessed - branchesAdded).coerceAtLeast(0),
    val assetsAdded: Int = 0,
    val assetsUpdated: Int = 0,
    val employeesAdded: Int = 0,
    val employeesUpdated: Int = 0,
    val locationsAdded: Int = 0,
    val nodesAdded: Int = 0,
    val nodesUpdated: Int = 0,
    val ticketsAdded: Int = 0,
    val ticketsUpdated: Int = 0,
    val transfersAdded: Int = 0,
    val maintenanceLogsAdded: Int = 0,
    val consumablesAdded: Int = 0,
    val consumablesUpdated: Int = 0,
    val consumableIssuesAdded: Int = 0,
    val optionsAdded: Int = 0
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("timestamp", timestamp)
        put("sourceDevice", sourceDevice)
        put("branchesProcessed", branchesProcessed)
        put("branchesAdded", branchesAdded)
        put("branchesCreated", branchesCreated)
        put("branchesMatched", branchesMatched)
        put("assetsAdded", assetsAdded)
        put("assetsUpdated", assetsUpdated)
        put("employeesAdded", employeesAdded)
        put("employeesUpdated", employeesUpdated)
        put("locationsAdded", locationsAdded)
        put("nodesAdded", nodesAdded)
        put("nodesUpdated", nodesUpdated)
        put("ticketsAdded", ticketsAdded)
        put("ticketsUpdated", ticketsUpdated)
        put("transfersAdded", transfersAdded)
        put("maintenanceLogsAdded", maintenanceLogsAdded)
        put("consumablesAdded", consumablesAdded)
        put("consumablesUpdated", consumablesUpdated)
        put("consumableIssuesAdded", consumableIssuesAdded)
        put("optionsAdded", optionsAdded)
    }
}

/**
 * Lightweight embedded loopback-only HTTP/JSON USB Sync Bridge (127.0.0.1:18475).
 *
 * Works strictly over USB cable via `adb forward tcp:18475 tcp:18475` from the TaminNet Windows app:
 * - Zero Wi-Fi or internet required
 * - Bound exclusively to localhost (127.0.0.1) so no external network device can reach it
 * - Protected by a per-session 4-digit PIN header (`X-Sync-Token` or `X-TaminNet-Pin`)
 *
 * Endpoints (supports both v1 Desktop protocol and legacy mobile endpoints):
 *   GET  /api/v1/status | /api/ping                     -> Device info & branch summary
 *   GET  /api/v1/export | /api/sync/export              -> Export Android full TaminNetSyncPackage JSON
 *   POST /api/v1/sync   | /api/sync/merge?policy=...    -> Merge incoming Windows package & return unified JSON + report
 */
class UsbSyncServer(
    private val port: Int = DEFAULT_PORT,
    private val onPingInfo: suspend () -> JSONObject,
    private val onExportPackage: suspend () -> String,
    private val onMergePackage: suspend (jsonBody: String, policy: UsbSyncConflictPolicy?) -> Pair<UsbSyncReport, String>,
    private val onStatusUpdate: (String) -> Unit
) {
    companion object {
        const val DEFAULT_PORT = 18475
        private const val TAG = "UsbSyncServer"
    }

    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    @Volatile
    var isRunning: Boolean = false
        private set

    var sessionPin: String = generatePin()
        private set

    private fun generatePin(): String = Random.nextInt(1000, 10000).toString()

    fun start(scope: CoroutineScope): Boolean {
        if (isRunning) return true
        sessionPin = generatePin()
        return try {
            val loopback = InetAddress.getByName("127.0.0.1")
            val socket = ServerSocket(port, 8, loopback)
            serverSocket = socket
            isRunning = true
            onStatusUpdate("در حال انتظار برای اتصال کابل USB از نسخه ویندوز...")

            acceptJob = scope.launch(Dispatchers.IO) {
                while (isActive && isRunning) {
                    try {
                        val client = socket.accept()
                        launch(Dispatchers.IO) {
                            handleClient(client)
                        }
                    } catch (_: SocketException) {
                        break
                    } catch (e: Throwable) {
                        Log.e(TAG, "Accept error", e)
                    }
                }
            }
            true
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to start USB Sync Server on port $port", e)
            isRunning = false
            onStatusUpdate("خطا در راه‌اندازی پورت محلی USB: ${e.localizedMessage}")
            false
        }
    }

    fun stop() {
        isRunning = false
        try {
            serverSocket?.close()
        } catch (_: Throwable) {
        }
        serverSocket = null
        acceptJob?.cancel()
        acceptJob = null
        onStatusUpdate("پل همگام‌سازی USB متوقف شد")
    }

    private suspend fun handleClient(socket: Socket) {
        socket.use { client ->
            client.soTimeout = 20_000
            val input = BufferedInputStream(client.getInputStream())
            val output = client.getOutputStream()
            try {
                val headerBytes = readHttpHeaderBytes(input) ?: return
                val headerText = String(headerBytes, Charsets.UTF_8)
                val headerLines = headerText.split("\r\n")
                val requestLine = headerLines.firstOrNull()?.trim() ?: return
                val parts = requestLine.split(" ")
                if (parts.size < 2) {
                    writeJsonResponse(output, 400, JSONObject().put("error", "Bad Request").toString())
                    return
                }

                val method = parts[0].uppercase()
                val rawTarget = parts[1]
                val path = rawTarget.substringBefore("?")
                val queryParams = parseQueryParams(rawTarget.substringAfter("?", ""))

                val headers = mutableMapOf<String, String>()
                for (i in 1 until headerLines.size) {
                    val line = headerLines[i]
                    val colon = line.indexOf(':')
                    if (colon > 0) {
                        headers[line.substring(0, colon).trim().lowercase()] = line.substring(colon + 1).trim()
                    }
                }

                // Validate PIN on sync endpoints (ping/status are open so Windows can discover the device)
                val providedPin = headers["x-sync-token"] ?: headers["x-taminnet-pin"] ?: queryParams["pin"].orEmpty()
                val isOpenStatusEndpoint = path == "/api/ping" || path == "/api/v1/status"
                if (!isOpenStatusEndpoint && providedPin != sessionPin) {
                    writeJsonResponse(output, 401, JSONObject().put("error", "کد اتصال USB نادرست است").toString())
                    return
                }

                val contentLength = headers["content-length"]?.toIntOrNull()?.coerceIn(0, 32 * 1024 * 1024) ?: 0
                val bodyBytes = if (contentLength > 0) readExactBytes(input, contentLength) else ByteArray(0)
                val bodyString = String(bodyBytes, Charsets.UTF_8)

                when {
                    method == "GET" && (path == "/api/ping" || path == "/api/v1/status") -> {
                        val deviceLabel = "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "Android Device" }
                        val info = onPingInfo().apply {
                            put("status", "ok")
                            put("app", "TaminNet")
                            put("platform", "android")
                            put("sourcePlatform", "ANDROID")
                            put("deviceName", deviceLabel)
                            put("sourceDevice", deviceLabel)
                            put("schemaVersion", 9)
                            put("port", port)
                            put("pinRequired", true)
                        }
                        onStatusUpdate("نسخه ویندوز از طریق کابل USB شناسایی شد")
                        writeJsonResponse(output, 200, info.toString())
                    }

                    method == "GET" && (path == "/api/sync/export" || path == "/api/v1/export") -> {
                        onStatusUpdate("در حال ارسال داده‌ها به نسخه ویندوز...")
                        val jsonPkg = onExportPackage()
                        onStatusUpdate("داده‌های اندروید با موفقیت به ویندوز ارسال شد")
                        writeJsonResponse(output, 200, jsonPkg)
                    }

                    method == "POST" && (path == "/api/sync/merge" || path == "/api/v1/sync") -> {
                        if (bodyString.isBlank()) {
                            writeJsonResponse(output, 400, JSONObject().put("error", "بسته همگام‌سازی خالی است").toString())
                            return
                        }
                        onStatusUpdate("در حال دریافت و ادغام هوشمند با نسخه ویندوز...")
                        val rawPolicyParam = queryParams["policy"]?.trim()
                        val explicitPolicy = if (!rawPolicyParam.isNullOrBlank()) {
                            UsbSyncConflictPolicy.fromKey(rawPolicyParam)
                        } else {
                            null
                        }
                        val (report, mergedPackageJson) = onMergePackage(bodyString, explicitPolicy)
                        val mergedObj = JSONObject(mergedPackageJson)
                        val responseObj = JSONObject().apply {
                            put("status", "ok")
                            put("report", report.toJson())
                            put("mergedPackage", mergedObj)
                            put("data", mergedObj)
                        }
                        onStatusUpdate("همگام‌سازی دوطرفه با موفقیت انجام شد")
                        writeJsonResponse(output, 200, responseObj.toString())
                    }

                    else -> {
                        writeJsonResponse(output, 404, JSONObject().put("error", "Not Found").toString())
                    }
                }
            } catch (e: org.json.JSONException) {
                Log.w(TAG, "Malformed JSON in USB Sync request", e)
                onStatusUpdate("خطا در ساختار JSON بسته همگام‌سازی دریافتی")
                runCatching {
                    writeJsonResponse(
                        output,
                        400,
                        JSONObject().put("error", "ساختار JSON بسته همگام‌سازی نامعتبر است: ${e.localizedMessage ?: "Invalid JSON"}").toString()
                    )
                }
            } catch (e: IllegalArgumentException) {
                Log.w(TAG, "Invalid USB Sync request", e)
                runCatching {
                    writeJsonResponse(
                        output,
                        400,
                        JSONObject().put("error", e.localizedMessage ?: "درخواست همگام‌سازی نامعتبر است").toString()
                    )
                }
            } catch (e: Throwable) {
                Log.e(TAG, "Unexpected error handling USB Sync client", e)
                onStatusUpdate("خطای غیرمنتظره در همگام‌سازی USB")
                runCatching {
                    writeJsonResponse(
                        output,
                        500,
                        JSONObject().put("error", "خطای داخلی سرور همگام‌سازی: ${e.localizedMessage ?: "Internal Error"}").toString()
                    )
                }
            }
        }
    }

    private fun readHttpHeaderBytes(input: BufferedInputStream): ByteArray? {
        val baos = ByteArrayOutputStream()
        var matched = 0
        var b: Int
        while (baos.size() < 32 * 1024) {
            b = input.read()
            if (b == -1) return null
            baos.write(b)
            matched = when {
                (matched == 0 && b == '\r'.code) -> 1
                (matched == 1 && b == '\n'.code) -> 2
                (matched == 2 && b == '\r'.code) -> 3
                (matched == 3 && b == '\n'.code) -> 4
                b == '\r'.code -> 1
                else -> 0
            }
            if (matched == 4) return baos.toByteArray()
        }
        return null
    }

    private fun readExactBytes(input: BufferedInputStream, length: Int): ByteArray {
        val buffer = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val read = input.read(buffer, offset, length - offset)
            if (read == -1) break
            offset += read
        }
        return if (offset == length) buffer else buffer.copyOf(offset)
    }

    private fun parseQueryParams(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        return query.split("&").mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx > 0) pair.substring(0, idx) to pair.substring(idx + 1) else null
        }.toMap()
    }

    private fun writeJsonResponse(output: OutputStream, statusCode: Int, body: String) {
        val statusText = when (statusCode) {
            200 -> "OK"
            400 -> "Bad Request"
            401 -> "Unauthorized"
            404 -> "Not Found"
            else -> "Error"
        }
        val bytes = body.toByteArray(Charsets.UTF_8)
        val header = buildString {
            append("HTTP/1.1 $statusCode $statusText\r\n")
            append("Content-Type: application/json; charset=utf-8\r\n")
            append("Content-Length: ${bytes.size}\r\n")
            append("Connection: close\r\n\r\n")
        }
        output.write(header.toByteArray(Charsets.US_ASCII))
        output.write(bytes)
        output.flush()
    }
}
