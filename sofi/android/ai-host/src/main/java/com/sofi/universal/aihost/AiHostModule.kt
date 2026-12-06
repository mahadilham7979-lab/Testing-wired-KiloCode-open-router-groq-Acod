package com.sofi.universal.aihost

import com.sofi.universal.core.CommandResult
import com.sofi.universal.core.FeatureFlags
import com.sofi.universal.core.ModuleContract
import com.sofi.universal.permissions.PermissionChecker

/**
 * ModuleContract adapter that exposes the AI Host backend through the
 * CommandEngine. Keeps the provider-agnostic [AiHostClient] out of the core
 * routing code and enforces the default-deny permission model.
 *
 * Behaviour:
 * - Disabled (no base URL) OR no trusted authentication available ->
 *   Denied("AI_HOST_DISABLED") and no network request is ever attempted.
 * - Permission not granted -> Denied.
 * - Success -> Success(text, {provider, model}).
 * - Transport failure -> Failure with a sanitized message (never crashes).
 *
 * The client supports multi-turn [AiHostContract.chat]; this module keeps the
 * single-shot "complete" command and the same permission + authentication gates.
 * Local transcript management lives in [ConversationModule] and never sends
 * network requests.
 *
 * Security: no credential is read from [args]. The token is attached by the
 * client from its trusted SessionTokenProvider.
 */
class AiHostModule(
    private val client: AiHostContract,
    private val permissions: PermissionChecker,
) : ModuleContract {

    override val id = "ai_host"
    override val featureFlag = FeatureFlags.AI_HOST_MODULE

    override fun capabilities(): List<String> = listOf("ai_host.complete")

    override suspend fun execute(command: String, args: Map<String, Any?>): CommandResult {
        if (!client.isEnabled || !client.isAuthAvailable) {
            return CommandResult.Denied(
                "AI_HOST_DISABLED: AI host is unavailable " +
                    "(base URL or trusted authentication not configured)",
            )
        }
        if (!permissions.isGranted("ai_host.complete")) {
            return CommandResult.Denied("ai_host.complete not granted")
        }
        return when (command) {
            "complete" -> {
                val prompt = args["prompt"] as? String
                    ?: return CommandResult.Denied("Missing prompt")
                val system = args["system"] as? String
                // Intentionally ignore any args["auth_token"]; credentials never
                // come from command arguments.
                try {
                    val reply = client.complete(prompt, system)
                    CommandResult.Success(
                        reply.text,
                        mapOf("provider" to reply.provider, "model" to reply.model),
                    )
                } catch (t: Throwable) {
                    // Sanitized: no raw body / token in the message.
                    CommandResult.Failure("AI host request failed", t)
                }
            }
            else -> CommandResult.Denied("Unknown ai_host command: $command")
        }
    }
}