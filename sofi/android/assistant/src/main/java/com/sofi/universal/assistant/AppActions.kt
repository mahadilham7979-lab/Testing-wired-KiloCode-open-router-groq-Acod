package com.sofi.universal.assistant

/**
 * Google Assistant App Actions integration (no Gemini, no custom model).
 * Maps App Action built-in intents to internal commands.
 */
object AppActions {

    data class Binding(val builtInIntent: String, val command: String)

    val BINDINGS: List<Binding> = listOf(
        Binding("actions.intent.OPEN_APP_FEATURE", "open_app"),
        Binding("actions.intent.GET_THINGS", "device_info"),
    )

    fun resolve(builtInIntent: String): String? =
        BINDINGS.firstOrNull { it.builtInIntent == builtInIntent }?.command
}