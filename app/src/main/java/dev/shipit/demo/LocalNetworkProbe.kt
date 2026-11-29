package dev.shipit.demo

import android.content.Context
import android.net.ConnectivityManager
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException

private const val SSDP_HOST = "239.255.255.250"
private const val SSDP_PORT = 1900
private const val PRINTER_PORT = 9100
private const val TIMEOUT_MS = 5_000

private val SSDP_SEARCH = listOf(
    "M-SEARCH * HTTP/1.1",
    "HOST: $SSDP_HOST:$SSDP_PORT",
    "MAN: \"ssdp:discover\"",
    "MX: 2",
    "ST: ssdp:all",
    "",
    "",
).joinToString("\r\n")

/**
 * The two calls every printer or scanner app makes on the LAN:
 * an SSDP discovery broadcast (UDP multicast) and a TCP connect
 * to the raw printing port 9100.
 */
class LocalNetworkProbe(private val context: Context) {

    fun printerAddress(literalIp: String?): InetAddress? {
        if (literalIp != null) {
            return InetAddress.getByName(literalIp)
        }
        val connectivity = context.getSystemService(
            ConnectivityManager::class.java,
        )
        val network = connectivity.activeNetwork
        val links = connectivity.getLinkProperties(network)
        val defaultRoute = links
            ?.routes
            ?.firstOrNull { it.isDefaultRoute && it.gateway != null }
        return defaultRoute?.gateway
    }

    fun discoverPrinters(): String {
        val group = InetAddress.getByName(SSDP_HOST)
        val payload = SSDP_SEARCH.toByteArray()
        DatagramSocket().use { socket ->
            socket.soTimeout = TIMEOUT_MS
            val probe = DatagramPacket(
                payload,
                payload.size,
                group,
                SSDP_PORT,
            )
            socket.send(probe)
            return "Discovery sent. " + countReplies(socket)
        }
    }

    fun connectToPrinter(address: InetAddress): String {
        val target = InetSocketAddress(address, PRINTER_PORT)
        Socket().use { socket ->
            socket.connect(target, TIMEOUT_MS)
            return "Connected to ${address.hostAddress}:$PRINTER_PORT"
        }
    }

    private fun countReplies(socket: DatagramSocket): String {
        val buffer = ByteArray(2048)
        var replies = 0
        try {
            while (true) {
                socket.receive(DatagramPacket(buffer, buffer.size))
                replies++
            }
        } catch (timeout: SocketTimeoutException) {
            // Discovery window closed.
        }
        return "$replies device(s) answered."
    }
}

fun Throwable.describe(): String {
    val name = this::class.java.simpleName
    return "$name: ${message ?: "no message"}"
}
