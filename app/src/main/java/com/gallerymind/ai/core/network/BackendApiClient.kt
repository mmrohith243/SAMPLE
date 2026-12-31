package com.gallerymind.ai.core.network

import com.gallerymind.ai.data.entity.EventEntity
import com.gallerymind.ai.data.entity.TaskEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

data class BackendHealth(
    val status: String,
    val version: String,
    val geminiConfigured: Boolean,
)

data class BackendAuthResult(
    val deviceId: String,
    val token: String,
    val expiresAtMillis: Long,
)

data class BackendSyncResult(
    val serverTimeMillis: Long,
    val mergedTaskCount: Int,
    val mergedEventCount: Int,
    val serverTasks: List<TaskEntity>,
    val serverEvents: List<EventEntity>,
)

data class BackendAiAnalysisResult(
    val provider: String,
    val title: String,
    val description: String,
    val category: String,
    val priority: String,
    val deadlineIsoDate: String?,
    val deadlineTime24h: String?,
    val sensitiveRedacted: Boolean,
)

/**
 * Opt-in HTTP client for the self-hosted GalleryMind AI Ktor backend.
 * Zero embedded API keys. Never invoked unless the user enables the backend in Settings.
 */
@Singleton
class BackendApiClient @Inject constructor() {

    private fun normalizeBaseUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim().trimEnd('/')
        require(trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
            "Backend URL must start with http:// or https://"
        }
        return trimmed
    }

    suspend fun checkHealth(baseUrl: String): Result<BackendHealth> = withContext(Dispatchers.IO) {
        runCatching {
            val body = execute("GET", "${normalizeBaseUrl(baseUrl)}/health", null, null)
            val json = JSONObject(body)
            BackendHealth(
                status = json.optString("status", "unknown"),
                version = json.optString("version", "1.0.0"),
                geminiConfigured = json.optBoolean("geminiConfigured", false)
            )
        }
    }

    suspend fun registerDevice(
        baseUrl: String,
        deviceId: String,
        displayName: String,
        role: String,
    ): Result<BackendAuthResult> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("deviceId", deviceId)
                put("displayName", displayName)
                put("role", role)
            }
            val body = execute("POST", "${normalizeBaseUrl(baseUrl)}/api/v1/auth/device", payload.toString(), null)
            val json = JSONObject(body)
            BackendAuthResult(
                deviceId = json.getString("deviceId"),
                token = json.getString("token"),
                expiresAtMillis = json.getLong("expiresAtMillis")
            )
        }
    }

    suspend fun sync(
        baseUrl: String,
        token: String,
        lastSyncedAtMillis: Long,
        tasks: List<TaskEntity>,
        events: List<EventEntity>,
    ): Result<BackendSyncResult> = withContext(Dispatchers.IO) {
        runCatching {
            val tasksArr = JSONArray().apply {
                tasks.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("title", t.title)
                        put("description", t.description)
                        put("category", t.category)
                        put("priority", t.priority)
                        if (t.dueDateMillis != null) put("dueDateMillis", t.dueDateMillis) else put("dueDateMillis", JSONObject.NULL)
                        put("hasTime", t.hasTime)
                        put("isCompleted", t.isCompleted)
                        put("isPinned", t.isPinned)
                        put("reminderLabel", t.reminderLabel)
                        put("notes", t.notes)
                        put("isDeleted", false)
                        put("updatedAt", t.updatedAt)
                    })
                }
            }
            val eventsArr = JSONArray().apply {
                events.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id)
                        put("title", e.title)
                        put("description", e.description)
                        put("category", e.category)
                        put("startMillis", e.startMillis)
                        put("endMillis", e.endMillis)
                        put("location", e.location)
                        put("isDeleted", false)
                        put("updatedAt", e.createdAt)
                    })
                }
            }
            val payload = JSONObject().apply {
                put("lastSyncedAtMillis", lastSyncedAtMillis)
                put("tasks", tasksArr)
                put("events", eventsArr)
            }
            val body = execute("POST", "${normalizeBaseUrl(baseUrl)}/api/v1/sync", payload.toString(), token)
            val json = JSONObject(body)
            val respTasks = mutableListOf<TaskEntity>()
            val rta = json.optJSONArray("tasks") ?: JSONArray()
            for (i in 0 until rta.length()) {
                val obj = rta.getJSONObject(i)
                if (obj.optBoolean("isDeleted", false)) continue
                val due = if (obj.isNull("dueDateMillis")) null else obj.getLong("dueDateMillis")
                respTasks.add(
                    TaskEntity(
                        id = obj.getLong("id"),
                        title = obj.getString("title"),
                        description = obj.optString("description"),
                        category = obj.optString("category", "Education"),
                        priority = obj.optString("priority", "Medium"),
                        dueDateMillis = due,
                        hasTime = obj.optBoolean("hasTime", true),
                        isCompleted = obj.optBoolean("isCompleted", false),
                        isPinned = obj.optBoolean("isPinned", false),
                        reminderLabel = obj.optString("reminderLabel", "None"),
                        notes = obj.optString("notes"),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
            val respEvents = mutableListOf<EventEntity>()
            val rea = json.optJSONArray("events") ?: JSONArray()
            for (i in 0 until rea.length()) {
                val obj = rea.getJSONObject(i)
                if (obj.optBoolean("isDeleted", false)) continue
                respEvents.add(
                    EventEntity(
                        id = obj.getLong("id"),
                        title = obj.getString("title"),
                        description = obj.optString("description"),
                        category = obj.optString("category", "Meetings"),
                        startMillis = obj.getLong("startMillis"),
                        endMillis = obj.getLong("endMillis"),
                        location = obj.optString("location"),
                        createdAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
            BackendSyncResult(
                serverTimeMillis = json.getLong("serverTimeMillis"),
                mergedTaskCount = json.optInt("mergedTaskCount", 0),
                mergedEventCount = json.optInt("mergedEventCount", 0),
                serverTasks = respTasks,
                serverEvents = respEvents
            )
        }
    }

    suspend fun enhanceWithAi(
        baseUrl: String,
        token: String,
        ocrText: String,
        referenceTimestampMillis: Long,
        consentGranted: Boolean,
    ): Result<BackendAiAnalysisResult> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("ocrText", ocrText)
                put("referenceTimestampMillis", referenceTimestampMillis)
                put("consentGranted", consentGranted)
            }
            val body = execute("POST", "${normalizeBaseUrl(baseUrl)}/api/v1/ai/analyze", payload.toString(), token)
            val json = JSONObject(body)
            BackendAiAnalysisResult(
                provider = json.optString("provider", "local-fallback"),
                title = json.optString("title"),
                description = json.optString("description"),
                category = json.optString("category", "Documents"),
                priority = json.optString("priority", "Medium"),
                deadlineIsoDate = json.optString("deadlineIsoDate").takeIf { it.isNotBlank() && it != "null" },
                deadlineTime24h = json.optString("deadlineTime24h").takeIf { it.isNotBlank() && it != "null" },
                sensitiveRedacted = json.optBoolean("sensitiveRedacted", false)
            )
        }
    }

    private fun execute(method: String, urlStr: String, body: String?, token: String?): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 8_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/json")
            if (!token.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $token")
            }
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
        }
        try {
            if (body != null) {
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val msg = runCatching { JSONObject(text).optString("error") }.getOrNull()?.takeIf { it.isNotBlank() }
                    ?: "HTTP $code"
                throw IOException(msg)
            }
            return text
        } finally {
            conn.disconnect()
        }
    }
}
