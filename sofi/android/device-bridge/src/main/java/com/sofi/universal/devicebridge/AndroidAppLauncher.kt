package com.sofi.universal.devicebridge

import android.content.Context
import android.content.Intent

/**
 * Android-only launch adapter. This is the SINGLE place that starts an
 * activity. It only opens a validated, user-selected, launchable package via
 * the public launcher intent — no chooser, no private components, no internal
 * data access.
 */
class AndroidAppLauncher(
    private val context: Context,
) : AppLaunchAdapter {

    override fun launch(request: LaunchRequest) {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setPackage(request.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

/**
 * Package-specific resolver. Uses resolveActivity with setPackage so ONLY the
 * requested package is checked — no enumeration of installed apps.
 */
class AndroidLauncherResolver(
    private val context: Context,
) : LauncherResolver {

    override fun isLaunchable(packageName: String): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setPackage(packageName)
        }
        return context.packageManager.resolveActivity(intent, 0) != null
    }
}