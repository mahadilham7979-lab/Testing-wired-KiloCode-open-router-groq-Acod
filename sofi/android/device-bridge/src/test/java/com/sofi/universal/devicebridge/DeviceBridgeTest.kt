package com.sofi.universal.devicebridge

import com.sofi.universal.core.CommandResult
import com.sofi.universal.permissions.ActionApprovalGate
import com.sofi.universal.permissions.PermissionChecker
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM unit tests for [DeviceBridge] and [AppDiscoveryProvider]. Uses fakes only
 * (no Android Context, no network) so they run via :device-bridge:testDebugUnitTest.
 */
class DeviceBridgeTest {

    private class FakePerms(val granted: Boolean) : PermissionChecker {
        override fun isGranted(id: String): Boolean = granted
    }

    private class FakeApproval(val approved: Boolean) : ActionApprovalGate {
        override fun isApproved(action: String): Boolean = approved
    }

    private class FakeLauncherSource(var apps: List<LauncherApp>) : LauncherAppSource {
        var calls = 0
            private set
        override fun queryLauncherApps(): List<LauncherApp> {
            calls++
            return apps
        }
    }

    private class FakeLaunchAdapter : AppLaunchAdapter {
        var launched: LaunchRequest? = null
            private set
        override fun launch(request: LaunchRequest) {
            launched = request
        }
    }

    private class FakeLauncherResolver(val launchable: Set<String>) : LauncherResolver {
        val queried = mutableListOf<String>()
        override fun isLaunchable(packageName: String): Boolean {
            queried.add(packageName)
            return packageName in launchable
        }
    }

    private class FakeBattery(val value: BatteryInfo) : BatterySource {
        override fun read(): BatteryInfo = value
    }

    private class FakeStorage(val value: StorageInfo) : StorageSource {
        override fun read(): StorageInfo = value
    }

    private class FakeConnectivity(val value: ConnectivityInfo) : ConnectivitySource {
        override fun read(): ConnectivityInfo = value
    }

    private fun bridge(
        perms: PermissionChecker = FakePerms(true),
        approval: ActionApprovalGate = FakeApproval(true),
        source: LauncherAppSource = FakeLauncherSource(
            listOf(LauncherApp("App A", "com.a", true)),
        ),
        adapter: AppLaunchAdapter = FakeLaunchAdapter(),
        resolver: LauncherResolver = FakeLauncherResolver(setOf("com.a")),
        battery: BatterySource = FakeBattery(BatteryInfo(80, "charging", true)),
        storage: StorageSource = FakeStorage(StorageInfo(100, 200)),
        connectivity: ConnectivitySource = FakeConnectivity(ConnectivityInfo("wifi")),
        info: () -> Map<String, Any?> = { mapOf("model" to "fake") },
    ): DeviceBridge = DeviceBridge(
        permissions = perms,
        approval = approval,
        discovery = AppDiscoveryProvider(source),
        launcher = AppLauncher(),
        launcherResolver = resolver,
        launchAdapter = adapter,
        battery = BatteryProvider(battery),
        storage = StorageProvider(storage),
        connectivity = ConnectivityProvider(connectivity),
        info = info,
    )

    @Test
    fun appsDenied_whenPermissionNotGranted_noProviderCall() = runTest {
        val src = FakeLauncherSource(emptyList())
        val b = bridge(perms = FakePerms(false), source = src)
        val r = b.execute("apps", emptyMap())
        assertTrue(r is CommandResult.Denied)
        assertEquals(0, src.calls)
    }

    @Test
    fun appsDenied_whenActionApprovalMissing_noProviderCall() = runTest {
        val src = FakeLauncherSource(emptyList())
        val b = bridge(perms = FakePerms(true), approval = FakeApproval(false), source = src)
        val r = b.execute("apps", emptyMap())
        assertTrue(r is CommandResult.Denied)
        assertTrue((r as CommandResult.Denied).reason.contains("approval"))
        assertEquals(0, src.calls)
    }

    @Test
    fun appsApproved_returnsLauncherMetadata() = runTest {
        val src = FakeLauncherSource(
            listOf(
                LauncherApp("App A", "com.a", true),
                LauncherApp("App B", "com.b", true),
            ),
        )
        val b = bridge(approval = FakeApproval(true), source = src)
        val r = b.execute("apps", emptyMap())
        assertTrue(r is CommandResult.Success)
        @Suppress("UNCHECKED_CAST")
        val apps = (r as CommandResult.Success).data["apps"] as List<Map<String, Any?>>
        assertEquals(2, apps.size)
        assertEquals("App A", apps[0]["label"])
        assertEquals("com.a", apps[0]["package"])
        assertEquals(true, apps[0]["launchable"])
    }

    @Test
    fun appsRefresh_bypassesCache() = runTest {
        val src = FakeLauncherSource(listOf(LauncherApp("App A", "com.a", true)))
        val b = bridge(approval = FakeApproval(true), source = src)
        b.execute("apps", emptyMap())
        b.execute("apps", emptyMap()) // within TTL -> cached
        assertEquals(1, src.calls)
        b.execute("apps", mapOf("refresh" to true))
        assertEquals(2, src.calls)
    }

    @Test
    fun launchDenied_whenPermissionNotGranted_noAdapterCall() = runTest {
        val adapter = FakeLaunchAdapter()
        val b = bridge(perms = FakePerms(false), adapter = adapter)
        val r = b.execute("launch", mapOf("package" to "com.a"))
        assertTrue(r is CommandResult.Denied)
        assertNull(adapter.launched)
    }

    @Test
    fun launchDenied_forInvalidOrNonLaunchablePackage() = runTest {
        val adapter = FakeLaunchAdapter()
        val b = bridge(adapter = adapter) // only com.a is launchable
        val r = b.execute("launch", mapOf("package" to "com.bad"))
        assertTrue(r is CommandResult.Denied)
        assertNull(adapter.launched)
    }

    @Test
    fun launchValid_invokesAdapterWithRequest() = runTest {
        val adapter = FakeLaunchAdapter()
        val b = bridge(adapter = adapter)
        val r = b.execute("launch", mapOf("package" to "com.a"))
        assertTrue(r is CommandResult.Success)
        assertNotNull(adapter.launched)
        assertEquals("com.a", adapter.launched!!.packageName)
    }

    @Test
    fun launch_doesNotEnumerateApps_andChecksOnlySelectedPackage() = runTest {
        val src = FakeLauncherSource(listOf(LauncherApp("App A", "com.a", true)))
        val resolver = FakeLauncherResolver(setOf("com.a"))
        val adapter = FakeLaunchAdapter()
        val b = bridge(source = src, resolver = resolver, adapter = adapter)
        val r = b.execute("launch", mapOf("package" to "com.a"))
        assertTrue(r is CommandResult.Success)
        assertEquals(0, src.calls)                       // no full app discovery
        assertEquals(listOf("com.a"), resolver.queried)   // only the selected package
    }

    @Test
    fun launchDenied_whenUserInitiationMissing_noResolverOrAdapterCall() = runTest {
        val resolver = FakeLauncherResolver(setOf("com.a"))
        val adapter = FakeLaunchAdapter()
        val b = bridge(approval = FakeApproval(false), resolver = resolver, adapter = adapter)
        val r = b.execute("launch", mapOf("package" to "com.a"))
        assertTrue(r is CommandResult.Denied)
        assertTrue((r as CommandResult.Denied).reason.contains("initiation"))
        assertTrue(resolver.queried.isEmpty())            // denied before any resolution
        assertNull(adapter.launched)
    }

    @Test
    fun batteryStorageConnectivity_returnExpectedKeys() = runTest {
        val b = bridge()
        val battery = b.execute("battery", emptyMap())
        assertTrue(battery is CommandResult.Success)
        assertEquals(80, (battery as CommandResult.Success).data["level"])
        assertEquals("charging", battery.data["status"])

        val storage = b.execute("storage", emptyMap())
        assertTrue(storage is CommandResult.Success)
        assertEquals(100L, (storage as CommandResult.Success).data["available_bytes"])
        assertEquals(200L, storage.data["total_bytes"])

        val connectivity = b.execute("connectivity", emptyMap())
        assertTrue(connectivity is CommandResult.Success)
        assertEquals("wifi", (connectivity as CommandResult.Success).data["type"])
    }

    @Test
    fun unknownCommand_denied() = runTest {
        val b = bridge()
        val r = b.execute("nope", emptyMap())
        assertTrue(r is CommandResult.Denied)
    }

    @Test
    fun infoCommand_stillWorks() = runTest {
        val b = bridge(info = { mapOf("model" to "Pixel") })
        val r = b.execute("info", emptyMap())
        assertTrue(r is CommandResult.Success)
        assertEquals("Pixel", (r as CommandResult.Success).data["model"])
    }

    @Test
    fun discovery_cachesWithinTtl_thenRefreshes() {
        val src = FakeLauncherSource(listOf(LauncherApp("App A", "com.a", true)))
        var now = 0L
        val provider = AppDiscoveryProvider(src, ttlMillis = 1_000, clock = { now })
        provider.apps()
        provider.apps()
        assertEquals(1, src.calls) // cached
        now = 2_000
        provider.apps()
        assertEquals(2, src.calls) // TTL expired
        provider.apps(refresh = true)
        assertEquals(3, src.calls) // explicit refresh
    }
}