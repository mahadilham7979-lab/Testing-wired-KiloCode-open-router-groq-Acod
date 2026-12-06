package com.sofi.universal.permissions

/**
 * Default-deny permission policy. Every capability starts denied and must be
 * explicitly granted by the user. Sensitive actions additionally require a
 * per-action approval token.
 */
object PermissionPolicy {

    enum class Risk { NORMAL, SENSITIVE, RESTRICTED }

    data class Spec(val id: String, val risk: Risk, val description: String)

    val ALL: List<Spec> = listOf(
        Spec("device.info", Risk.NORMAL, "Read basic device information"),
        Spec("overlay.draw", Risk.SENSITIVE, "Draw the floating orb over other apps"),
        Spec("wallpaper.set", Risk.SENSITIVE, "Change the device wallpaper"),
        Spec("voice.listen", Risk.SENSITIVE, "Listen to voice input"),
        Spec("assistant.actions", Risk.NORMAL, "Handle Google Assistant App Actions"),
        Spec("samsung.api", Risk.NORMAL, "Use Samsung official device APIs"),
        Spec("ai_host.complete", Risk.SENSITIVE, "Send a prompt to the AI host backend"),
        Spec("tool.exec", Risk.RESTRICTED, "Execute an external tool integration"),
    )

    fun spec(id: String): Spec? = ALL.firstOrNull { it.id == id }
}