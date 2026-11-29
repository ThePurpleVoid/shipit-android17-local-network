package dev.shipit.demo

import androidx.compose.runtime.Composable

object Variant {
    const val LABEL = "broken"
    const val PERMISSIONS = "INTERNET only, targetSdk 37"
}

/**
 * Before Android 17, INTERNET was enough to reach the LAN.
 * This flavor bumps targetSdk to 37 and changes nothing else.
 */
@Composable
fun rememberLocalNetworkGate(): LocalNetworkGate {
    return LocalNetworkGate(
        isGranted = true,
        statusText = "never checked",
        request = {},
    )
}
