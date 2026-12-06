package com.sofi.universal.aihost

/**
 * Provider-independent contract between the Android app and the AI Host backend.
 * The app never talks to Groq/Hermes directly; it only talks to this backend,
 * which holds the API keys server-side.
 *
 * Security: credentials are NEVER accepted through command arguments. The token
 * (if any) is obtained by the client from a trusted [SessionTokenProvider].
 */
interface AiHostContract {
    /** True when a base URL is configured. False means the AI host is disabled. */
    val isEnabled: Boolean

    /**
     * True when a trusted authentication source is available. While false the
     * AI host stays disabled and no protected request is attempted.
     */
    val isAuthAvailable: Boolean

    /**
     * Request a completion. No credential is passed by the caller; the client
     * attaches a short-lived token from its trusted [SessionTokenProvider].
     */
    suspend fun complete(prompt: String, system: String?): AiHostReply
}

data class AiHostReply(val text: String, val provider: String, val model: String)