package dev.shipit.demo

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LocalNetworkGate(
    val isGranted: Boolean,
    val statusText: String,
    val request: () -> Unit,
)

private enum class Outcome { IDLE, WORKING, OK, FAILED }

private class Status(val outcome: Outcome, val text: String)

private val Green = Color(0xFF7EE787)
private val Red = Color(0xFFFF7B72)
private val Amber = Color(0xFFF2CC60)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val printerHost = intent.getStringExtra("printerHost")
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(Modifier.fillMaxSize()) {
                    PrinterScreen(printerHost)
                }
            }
        }
    }
}

@Composable
private fun PrinterScreen(printerHost: String?) {
    val context = LocalContext.current
    val probe = remember { LocalNetworkProbe(context) }
    val gate = rememberLocalNetworkGate()
    val scope = rememberCoroutineScope()
    var status by remember {
        mutableStateOf(Status(Outcome.IDLE, "Tap a button to start."))
    }

    fun run(label: String, block: () -> String) {
        if (!gate.isGranted) {
            status = Status(
                Outcome.FAILED,
                "Local network permission needed.\nAsking now.",
            )
            gate.request()
            return
        }
        status = Status(Outcome.WORKING, "$label\nWorking...")
        scope.launch {
            val started = SystemClock.elapsedRealtime()
            val result = withContext(Dispatchers.IO) {
                runCatching(block)
            }
            val elapsed = SystemClock.elapsedRealtime() - started
            status = result.fold(
                onSuccess = {
                    Status(Outcome.OK, "$label\n$it\n(${elapsed} ms)")
                },
                onFailure = {
                    val text = "$label\n${it.describe()}"
                    Status(Outcome.FAILED, "$text\n(${elapsed} ms)")
                },
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Printer Finder",
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
        )
        InfoLine("Build", Variant.LABEL)
        InfoLine("Target SDK", "37 (Android 17)")
        InfoLine("Manifest", Variant.PERMISSIONS)
        InfoLine("Local network", gate.statusText)
        Button(
            onClick = {
                run("SSDP discovery (UDP multicast)") {
                    probe.discoverPrinters()
                }
            },
            modifier = Modifier.fillMaxWidth().height(64.dp),
        ) {
            Text("Find printers", fontSize = 22.sp)
        }
        Button(
            onClick = {
                val address = probe.printerAddress(printerHost)
                if (address == null) {
                    status = Status(
                        Outcome.FAILED,
                        "No Wi-Fi or Ethernet gateway found.",
                    )
                } else {
                    val label = "TCP ${address.hostAddress}:9100"
                    run(label) {
                        probe.connectToPrinter(address)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(64.dp),
        ) {
            Text("Connect to printer", fontSize = 22.sp)
        }
        ResultCard(status)
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Text(
        text = "$label: $value",
        fontSize = 20.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ResultCard(status: Status) {
    val color = when (status.outcome) {
        Outcome.IDLE -> MaterialTheme.colorScheme.onSurface
        Outcome.WORKING -> Amber
        Outcome.OK -> Green
        Outcome.FAILED -> Red
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Text(
            text = status.text,
            modifier = Modifier.padding(20.dp),
            fontSize = 22.sp,
            fontFamily = FontFamily.Monospace,
            color = color,
        )
    }
}
