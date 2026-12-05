package com.sofi.universal.voice

import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import com.sofi.universal.core.CommandResult
import com.sofi.universal.core.FeatureFlags
import com.sofi.universal.core.ModuleContract
import com.sofi.universal.permissions.PermissionManager

/**
 * Voice interaction module. Gated by VOICE_INTERACTION. Produces a launchable
 * recognizer intent; recognition happens only after voice.listen is granted.
 * No silent always-on microphone.
 */
class VoiceInteraction(
    private val context: Context,
    private val permissions: PermissionManager,
) : ModuleContract {

    override val id = "voice"
    override val featureFlag = FeatureFlags.VOICE_INTERACTION

    override fun capabilities(): List<String> = listOf("voice.listen")

    override suspend fun execute(command: String, args: Map<String, Any?>): CommandResult {
        if (!permissions.isGranted("voice.listen")) {
            return CommandResult.Denied("voice.listen not granted")
        }
        return when (command) {
            "listen" -> {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                    )
                }
                CommandResult.Success("recognizer intent ready", mapOf("intent" to intent))
            }
            "parse" -> {
                val text = args["text"] as? String ?: ""
                val parsed = AssistantIntents.parse(text)
                CommandResult.Success("parsed", mapOf("intent" to parsed))
            }
            else -> CommandResult.Denied("Unknown voice command: $command")
        }
    }
}