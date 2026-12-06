package com.sofi.universal.aihost

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

/**
 * Sanitized AI host error. Carries only an HTTP status code — never a raw
 * response body, token or secret — so it is safe to surface to callers/logs.
 */
class AiHostException(val code: Int) :
    Exception("AI host request failed (HTTP $code)")

/**
 * HTTP client for the SOFI AI Host backend. Provider-agnostic: it POSTs to
 * /v1/chat and the backend decides Groq vs Hermes. No API keys on device.
 *
 * Security:
 * - The base URL MUST use HTTPS; a non-HTTPS URL is rejected at construction
 *   (no silent downgrade to cleartext).
 * - The bearer token comes ONLY from a trusted [SessionTokenProvider]; it is
 *   never accepted from command arguments.
 * - Errors are sanitized ([AiHostException]); raw response bodies are never
 *   included in exceptions or logs.
 */
class AiHostClient(
    private val baseUrl: String,
    private val tokenProvider: SessionTokenProvider? = null,
    private val client: OkHttpClient = OkHttpClient(),
) : AiHostContract {

    init {
        if (baseUrl.isNotBlank() && !baseUrl.startsWith("https://")) {
            throw IllegalArgumentException(
                "AI host base URL must use HTTPS (got a non-HTTPS URL)",
            )
        }
    }

    override val isEnabled: Boolean get() = baseUrl.isNotBlank()

    override val isAuthAvailable: Boolean get() = tokenProvider != null

    override suspend fun complete(prompt: String, system: String?): AiHostReply {
        val messages = ArrayList<ChatMessage>(2)
        if (!system.isNullOrBlank()) messages.add(ChatMessage("system", system))
        messages.add(ChatMessage("user", prompt))
        return chat(messages)
    }

    override suspend fun chat(messages: List<ChatMessage>): AiHostReply =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().apply {
                val arr = JSONArray()
                messages.forEach { m ->
                    arr.put(
                        JSONObject().apply {
                            put("role", m.role)
                            put("content", m.content)
                        },
                    )
                }
                put("messages", arr)
            }
            val body = payload.toString()
                .toRequestBody("application/json".toMediaType())
            val builder = Request.Builder()
                .url("$baseUrl/v1/chat")
                .post(body)
            // Token only from the trusted provider; never from command args.
            tokenProvider?.token()?.takeIf { it.isNotBlank() }?.let {
                builder.header("Authorization", "Bearer $it")
            }
            val request = builder.build()

            client.newCall(request).execute().use { resp ->
                val raw = resp.body?.string() ?: "{}"
                if (!resp.isSuccessful) {
                    // Sanitized: do not expose the raw body or any token.
                    throw AiHostException(resp.code)
                }
                val json = JSONObject(raw)
                AiHostReply(
                    text = json.optString("text"),
                    provider = json.optString("provider", "unknown"),
                    model = json.optString("model", "unknown"),
                )
            }
        }
}