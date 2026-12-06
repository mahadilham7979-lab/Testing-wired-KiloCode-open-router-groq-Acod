package com.sofi.universal.devicebridge

import android.content.Context
import com.sofi.universal.core.CommandResult
import com.sofi.universal.core.FeatureFlags
import com.sofi.universal.core.ModuleContract
import com.sofi.universal.permissions.ActionApprovalGate
import com.sofi.universal.permissions.DenyAllActionApprovalGate
import com.sofi.universal.permissions.PermissionChecker

/**
 * Core device bridge module. Always enabled. Exposes safe, permission-checked
 * device queries and user-initiated actions to the command engine.
 *
 * Security:
 * - Every command requires its capability grant ([PermissionChecker]).
 * - `device.apps` (SENSITIVE) additionally requires a CURRENT-ACTION approval
 *   via [ActionApprovalGate]; a persistent grant alone is never sufficient.
 * - `device.launch` requires a current-action user-initiation approval and
 *   validates ONLY the selected package (never enumerates installed apps).
 * - The production gate is default-deny until the P11 approval UI exists, so
 *   app discovery and launching stay fail-closed.
 * - `startActivity` happens only inside [AndroidAppLauncher].
 */
class DeviceBridge(
    private val permissions: PermissionChecker,
    private val approval: ActionApprovalGate,
    private val discovery: AppDiscoveryProvider,
    private val launcher: AppLauncher,
    private val launcherResolver: LauncherResolver,
    private val launchAdapter: AppLaunchAdapter,
    private val battery: BatteryProvider,
    private val storage: StorageProvider,
    private val connectivity: ConnectivityProvider,
    private val info: () -> Map<String, Any?>,
) : ModuleContract {

    /**
     * Production constructor used by [com.sofi.universal.SoFiApplication].
     * Wires Android sources and the default-deny approval gate.
     */
    constructor(context: Context, permissions: PermissionChecker) : this(
        permissions = permissions,
        approval = DenyAllActionApprovalGate(),
        discovery = AppDiscoveryProvider(AndroidLauncherAppSource(context)),
        launcher = AppLauncher(),
        launcherResolver = AndroidLauncherResolver(context),
        launchAdapter = AndroidAppLauncher(context),
        battery = BatteryProvider(AndroidBatterySource(context)),
        storage = StorageProvider(AndroidStorageSource(context)),
        connectivity = ConnectivityProvider(AndroidConnectivitySource(context)),
        info = { DeviceInfoProvider(context).summary() },
    )

    override val id = "device_bridge"
    override val featureFlag = FeatureFlags.CORE_DEVICE_BRIDGE

    override fun capabilities(): List<String> = listOf(
        "device.info",
        "device.apps",
        "device.launch",
        "device.battery",
        "device.storage",
        "device.connectivity",
    )

    override suspend fun execute(command: String, args: Map<String, Any?>): CommandResult {
        val spec = when (command) {
            "info" -> "device.info"
            "apps" -> "device.apps"
            "launch" -> "device.launch"
            "battery" -> "device.battery"
            "storage" -> "device.storage"
            "connectivity" -> "device.connectivity"
            else -> return CommandResult.Denied("Unknown device command: $command")
        }
        if (!permissions.isGranted(spec)) {
            return CommandResult.Denied("$spec not granted")
        }
        return when (command) {
            "info" -> CommandResult.Success("device info", info())

            "apps" -> {
                // SENSITIVE: capability grant is NOT enough; require per-action approval.
                if (!approval.isApproved("device.apps")) {
                    return CommandResult.Denied("device.apps action approval required")
                }
                val refresh = args["refresh"] as? Boolean ?: false
                val apps = discovery.apps(refresh).map {
                    mapOf(
                        "label" to it.label,
                        "package" to it.packageName,
                        "launchable" to it.launchable,
                    )
                }
                CommandResult.Success("apps", mapOf("apps" to apps))
            }

            "launch" -> {
                // User-initiated boundary: a bare device.launch grant does NOT prove
                // this request came from a user tap. Require a current-action
                // user-initiation approval (default-deny until the P11 UI exists).
                if (!approval.isApproved("device.launch")) {
                    return CommandResult.Denied("device.launch user initiation required")
                }
                val pkg = args["package"] as? String
                // Validate ONLY the selected package; never enumerate installed apps.
                val request = launcher.validate(pkg, launcherResolver)
                    ?: return CommandResult.Denied("Invalid or non-launchable package")
                launchAdapter.launch(request)
                CommandResult.Success("launched", mapOf("package" to request.packageName))
            }

            "battery" -> {
                val b = battery.info()
                CommandResult.Success(
                    "battery",
                    mapOf("level" to b.level, "status" to b.status, "charging" to b.charging),
                )
            }

            "storage" -> {
                val s = storage.info()
                CommandResult.Success(
                    "storage",
                    mapOf("available_bytes" to s.availableBytes, "total_bytes" to s.totalBytes),
                )
            }

            "connectivity" -> {
                val c = connectivity.info()
                CommandResult.Success("connectivity", mapOf("type" to c.type))
            }

            else -> CommandResult.Denied("Unknown device command: $command")
        }
    }
}