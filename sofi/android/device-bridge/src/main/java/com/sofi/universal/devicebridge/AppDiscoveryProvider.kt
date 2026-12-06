package com.sofi.universal.devicebridge

import android.content.Intent

/**
 * A user-visible launcher app. Only minimum metadata is kept: label, package
 * name and launcher availability. No icons, paths or private data.
 */
data class LauncherApp(
    val label: String,
    val packageName: String,
    val launchable: Boolean,
)

/** Data source for launcher apps. Abstracted so JVM tests can inject fakes. */
interface LauncherAppSource {
    fun queryLauncherApps(): List<LauncherApp>
}

/**
 * Discovers launcher apps with a small in-memory cache.
 *
 * - Lazy: no scan at construction / app startup.
 * - 5-minute TTL; explicit [apps] (refresh = true) bypasses the cache.
 * - Only minimum metadata is cached.
 * - No arbitrary app-count cap.
 */
class AppDiscoveryProvider(
    private val source: LauncherAppSource,
    private val ttlMillis: Long = 5 * 60 * 1000L,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {

    @Volatile
    private var cache: List<LauncherApp>? = null

    @Volatile
    private var cachedAt: Long = 0L

    @Synchronized
    fun apps(refresh: Boolean = false): List<LauncherApp> {
        val now = clock()
        val current = cache
        if (!refresh && current != null && now - cachedAt < ttlMillis) {
            return current
        }
        val fresh = source.queryLauncherApps()
        cache = fresh
        cachedAt = now
        return fresh
    }

    @Synchronized
    fun invalidate() {
        cache = null
        cachedAt = 0L
    }
}

/**
 * Android source. Uses launcher-intent package visibility ONLY (no
 * QUERY_ALL_PACKAGES). The <queries> declaration lives in the module manifest.
 */
class AndroidLauncherAppSource(
    private val context: android.content.Context,
) : LauncherAppSource {

    override fun queryLauncherApps(): List<LauncherApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .map { info ->
                LauncherApp(
                    label = info.loadLabel(pm).toString(),
                    packageName = info.activityInfo.packageName,
                    launchable = true,
                )
            }
            .distinctBy { it.packageName }
    }
}