package com.sofi.universal.aihost

/**
 * Provider-independent contract between the Android app and the AI Host backend.
 * The app never talks to Groq/Hermes directly; it only talks to this backend,
 * which holds the API keys server-side.
 */
interface AiHostContract {
    suspend fun complete(prompt: String, system: String?): AiHostReply
}

data class AiHostReply(val text: String, val provider: String, val model: String)