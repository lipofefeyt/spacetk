package com.example.spacetk

/** First Android version that blocks local-network traffic without ACCESS_LOCAL_NETWORK. */
private const val FIRST_SDK_WITH_LOCAL_NETWORK_PERMISSION = 37

private val LOOPBACK_IPV4 = Regex("""127(\.\d{1,3}){3}""")

/**
 * Whether ACCESS_LOCAL_NETWORK should be held before connecting to [host]. Loopback never leaves
 * the device (for example a USB `adb reverse` tunnel), so it needs nothing. Any other address is
 * treated as possibly local, since a host name does not say which network it resolves to.
 */
fun needsLocalNetworkPermission(sdkInt: Int, host: String): Boolean {
    if (sdkInt < FIRST_SDK_WITH_LOCAL_NETWORK_PERMISSION) return false
    val name = host.trim()
    val isLoopback = name.equals("localhost", ignoreCase = true) ||
        name == "[::1]" ||
        LOOPBACK_IPV4.matches(name)
    return name.isNotEmpty() && !isLoopback
}
