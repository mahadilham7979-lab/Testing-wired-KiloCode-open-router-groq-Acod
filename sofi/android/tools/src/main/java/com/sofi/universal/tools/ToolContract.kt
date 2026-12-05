package com.sofi.universal.tools

/**
 * A tool integration is an external app SOFI can hand a vetted request to.
 * Implementations must only use public, documented launch mechanisms (intents /
 * App Actions). No root, no shell, no Accessibility.
 */
interface ToolIntegration {
    val id: String
    val featureFlag: String
    val targetPackage: String?
    fun isAvailable(): Boolean
    fun launchSpec(action: String, args: Map<String, Any?>): ToolResult
}