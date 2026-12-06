package com.sofi.universal.devicebridge

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/** Active network type: "wifi" | "cellular" | "ethernet" | "vpn" | "none" | "unknown". */
data class ConnectivityInfo(val type: String)

/** Data source abstraction so JVM tests can inject fakes. */
interface ConnectivitySource {
    fun read(): ConnectivityInfo
}

class ConnectivityProvider(private val source: ConnectivitySource) {
    fun info(): ConnectivityInfo = source.read()
}

/** Android source. Requires ACCESS_NETWORK_STATE (normal permission). */
class AndroidConnectivitySource(
    private val context: Context,
) : ConnectivitySource {

    override fun read(): ConnectivityInfo {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return ConnectivityInfo("none")
        val network = cm.activeNetwork ?: return ConnectivityInfo("none")
        val caps = cm.getNetworkCapabilities(network) ?: return ConnectivityInfo("unknown")
        val type = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "vpn"
            else -> "unknown"
        }
        return ConnectivityInfo(type)
    }
}