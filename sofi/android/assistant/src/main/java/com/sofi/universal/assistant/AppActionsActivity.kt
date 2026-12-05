package com.sofi.universal.assistant

import android.app.Activity
import android.os.Bundle

/**
 * Entry point Activity referenced by AndroidManifest.xml for App Actions.
 *
 * HONEST SCOPE: This is a minimal placeholder, NOT a working Google Assistant
 * App Actions integration. It accepts an optional built-in intent name, resolves
 * it to an internal command string via [AppActions] (a static lookup table), and
 * finishes without any UI. No Assistant fulfilment, no voice, no cloud call is
 * performed here. Real App Actions handling must be added separately and only
 * claimed once an actual end-to-end integration exists.
 */
class AppActionsActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val builtInIntent = intent?.getStringExtra(EXTRA_BUILT_IN_INTENT)
        val resolvedCommand = builtInIntent?.let { AppActions.resolve(it) }
        // No-op handoff: a future integration layer would consume resolvedCommand.
        // Kept dependency-free on purpose so it never blocks the app build.
        intent?.putExtra(EXTRA_RESOLVED_COMMAND, resolvedCommand)
        finish()
    }

    companion object {
        const val EXTRA_BUILT_IN_INTENT = "sofi.extra.BUILT_IN_INTENT"
        const val EXTRA_RESOLVED_COMMAND = "sofi.extra.RESOLVED_COMMAND"
    }
}