package com.sofi.universal.aihost

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * HTTP client for the SOFI AI Host backend. Provider-agnostic: it POSTs to
 * /v1/complete and the backend decides Groq vs Hermes. No API keys on device.
 */
class AiHostClient(
    private val baseUrl: String,
    private val client: OkHttpClient = OkHttpClient(),
) : AiHostContract {

    override suspend fun complete(prompt: String, system: String?): AiHostReply =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().apply {
                put("prompt", prompt)
                if (system != null) put("system", system)
            }
            val body = payload.toString()
                .toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url("$baseUrl/v1/complete")
                .post(body)
                .build()

            client.newCall(request).execute().use { resp ->
                val raw = resp.body?.string() ?: "{}"
                if (!resp.isSuccessful) {
                    throw RuntimeException("AI Host error ${resp.code}: $raw")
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