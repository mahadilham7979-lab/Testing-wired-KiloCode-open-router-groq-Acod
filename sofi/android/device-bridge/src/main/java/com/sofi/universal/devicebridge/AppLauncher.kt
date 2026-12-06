package com.sofi.universal.devicebridge

/**
 * A validated request to open an app. Produced only after the package has been
 * validated and confirmed launchable.
 */
data class LaunchRequest(val packageName: String)

/**
 * Validates a user-selected launch target. Pure logic (no Android), so JVM
 * tests can verify that invalid / non-launchable packages are rejected.
 */
class AppLauncher {

    /**
     * Validates a single user-selected launch target WITHOUT enumerating the
     * installed app list. Only the given package's launcher availability is
     * checked, so `device.launch` never triggers full app discovery.
     *
     * @param packageName user-selected package (may be null/blank).
     * @param resolver package-specific launcher availability check.
     * @return a [LaunchRequest] only if the package is valid and launchable.
     */
    fun validate(packageName: String?, resolver: LauncherResolver): LaunchRequest? {
        if (packageName.isNullOrBlank()) return null
        if (!resolver.isLaunchable(packageName)) return null
        return LaunchRequest(packageName)
    }
}

/**
 * Package-specific launcher availability. Implementations MUST NOT enumerate
 * installed apps; they resolve only the requested package.
 */
interface LauncherResolver {
    fun isLaunchable(packageName: String): Boolean
}

/**
 * Abstraction over the actual launch. The Android implementation is the ONLY
 * place that calls `startActivity`; JVM tests use a fake adapter.
 */
interface AppLaunchAdapter {
    fun launch(request: LaunchRequest)
}