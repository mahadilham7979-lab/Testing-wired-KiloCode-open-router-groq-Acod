package com.sofi.universal.aihost

/**
 * Trusted source of short-lived session tokens.
 *
 * Implemented by the app's session layer (backed by secure storage), NEVER by
 * untrusted command arguments. The AI host client asks this provider for a
 * token; it never accepts a token supplied through [AiHostModule] command args.
 *
 * No concrete issuer, endpoint, signing key or token format is defined here.
 * That integration is pending a real trusted issuer contract. Until an
 * implementation exists, [token] returns null and the AI host stays disabled.
 */
interface SessionTokenProvider {
    /** Return a valid short-lived bearer token, or null if none is available. */
    fun token(): String?
}