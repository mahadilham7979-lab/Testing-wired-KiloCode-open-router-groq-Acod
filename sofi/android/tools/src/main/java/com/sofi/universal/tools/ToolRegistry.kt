package com.sofi.universal.tools

import com.sofi.universal.core.FeatureFlags

/**
 * Registry of external tool integrations. Each integration is gated by its own
 * feature flag so disabling one tool never affects the others.
 */
class ToolRegistry(private val flags: FeatureFlags) {

    private val tools = LinkedHashMap<String, ToolIntegration>()

    fun register(tool: ToolIntegration) {
        if (!flags.isEnabled(tool.featureFlag)) return
        tools[tool.id] = tool
    }

    fun get(id: String): ToolIntegration? = tools[id]

    fun available(): List<String> =
        tools.values.filter { it.isAvailable() }.map { it.id }

    fun launch(id: String, action: String, args: Map<String, Any?> = emptyMap()): ToolResult {
        val tool = tools[id] ?: return ToolResult.Blocked("Tool '$id' not registered")
        if (!tool.isAvailable()) return ToolResult.Unavailable("Tool '$id' not installed")
        return tool.launchSpec(action, args)
    }
}