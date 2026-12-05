package com.sofi.universal.voice

/**
 * Maps a recognised utterance to a structured intent the command engine can
 * route. Uses only local string matching — no cloud STT, no Gemini.
 */
object AssistantIntents {

    data class Intent(val action: String, val slots: Map<String, String>)

    private val rules: List<Pair<Regex, (MatchResult) -> Intent>> = listOf(
        Regex("(?:open|launch)\\s+(\\w+)", RegexOption.IGNORE_CASE) to { m ->
            Intent("open_app", mapOf("app" to m.groupValues[1]))
        },
        Regex("(?:set|change)\\s+wallpaper", RegexOption.IGNORE_CASE) to {
            Intent("set_wallpaper", emptyMap())
        },
        Regex("device\\s+info", RegexOption.IGNORE_CASE) to {
            Intent("device_info", emptyMap())
        },
    )

    fun parse(utterance: String): Intent? {
        val text = utterance.trim()
        for ((regex, build) in rules) {
            val match = regex.find(text) ?: continue
            return build(match)
        }
        return null
    }
}