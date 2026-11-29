package dev.shipit.demo

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

object Variant {
    const val LABEL = "fixed"
    const val PERMISSIONS = "INTERNET + ACCESS_LOCAL_NETWORK"
}

@Composable
fun rememberLocalNetworkGate(): LocalNetworkGate {
    val context = LocalContext.current
    val permission = Manifest.permission.ACCESS_LOCAL_NETWORK
    var granted by remember {
        val state = context.checkSelfPermission(permission)
        mutableStateOf(state == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { result ->
        granted = result
    }
    val statusText = if (granted) {
        "granted"
    } else {
        "not granted"
    }
    return LocalNetworkGate(
        isGranted = granted,
        statusText = statusText,
        request = { launcher.launch(permission) },
    )
}
