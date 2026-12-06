package com.sofi.universal.aihost

import com.sofi.universal.core.CommandResult
import com.sofi.universal.core.FeatureFlags
import com.sofi.universal.core.ModuleContract

/**
 * ModuleContract adapter for local, bounded conversation transcript management.
 *
 * Scope (P9-A): local in-memory transcript operations only. This module does
 * NOT send anything to the network — the AI Host (AiHostModule) remains the
 * only component that performs network requests, and it stays disabled until a
 * trusted session token exists (P9-B).
 *
 * Feature-gated by [FeatureFlags.CONVERSATION_MODULE] (default OFF). No new
 * permission spec is introduced in this batch.
 *
 * Commands:
 * - append   {conversationId, role, content}
 * - history  {conversationId}
 * - clear    {conversationId}
 * - clear_all {}
 */
class ConversationModule(
    private val store: ConversationStore = ConversationStore(),
) : ModuleContract {

    override val id = "conversation"
    override val featureFlag = FeatureFlags.CONVERSATION_MODULE

    override fun capabilities(): List<String> = listOf(
        "conversation.append",
        "conversation.history",
        "conversation.clear",
        "conversation.clear_all",
    )

    override suspend fun execute(command: String, args: Map<String, Any?>): CommandResult {
        when (command) {
            "clear_all" -> {
                store.clearAll()
                return CommandResult.Success("cleared_all")
            }
        }

        val conversationId = args["conversationId"] as? String
            ?: return CommandResult.Denied("Missing conversationId")

        return when (command) {
            "append" -> {
                val role = args["role"] as? String
                    ?: return CommandResult.Denied("Missing role")
                val content = args["content"] as? String
                    ?: return CommandResult.Denied("Missing content")
                val message = try {
                    ChatMessage(role, content)
                } catch (t: IllegalArgumentException) {
                    return CommandResult.Denied(t.message ?: "Invalid message")
                }
                if (!store.append(conversationId, message)) {
                    return CommandResult.Denied(
                        "Conversation bound reached (message too large, " +
                            "too many messages, or total text cap)",
                    )
                }
                CommandResult.Success(
                    "appended",
                    mapOf("conversationId" to conversationId),
                )
            }

            "history" -> {
                val messages = store.messages(conversationId).map {
                    mapOf("role" to it.role, "content" to it.content)
                }
                CommandResult.Success(
                    "history",
                    mapOf("conversationId" to conversationId, "messages" to messages),
                )
            }

            "clear" -> {
                store.clear(conversationId)
                CommandResult.Success("cleared", mapOf("conversationId" to conversationId))
            }

            else -> CommandResult.Denied("Unknown conversation command: $command")
        }
    }
}