package com.example.network

import com.example.data.CloudflareEndpointNode
import java.net.ConnectException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

class EndpointScanner {

  /**
   * Probes each Cloudflare edge endpoint concurrently by measuring TCP round-trip time
   * to port 443 (accepting both TLS handshake completion and immediate TCP RST as valid
   * Cloudflare edge RTT signals, while filtering out dropped/timed-out routes).
   */
  suspend fun scanAll(
    nodes: List<CloudflareEndpointNode>,
    timeoutMs: Int = 1100,
  ): List<CloudflareEndpointNode> =
    withContext(Dispatchers.IO) {
      coroutineScope {
        val concreteResults =
          nodes
            .filter { !it.isAuto }
            .map { node ->
              async {
                val rtt = probeHostRtt(node.host, timeoutMs)
                node.copy(latencyMs = rtt, isChecking = false)
              }
            }
            .awaitAll()

        val bestLatency = concreteResults.mapNotNull { it.latencyMs }.minOrNull()
        val autoNode =
          nodes.firstOrNull { it.isAuto }?.copy(latencyMs = bestLatency, isChecking = false)

        buildList {
          if (autoNode != null) add(autoNode)
          addAll(
            concreteResults.sortedWith(
              compareBy<CloudflareEndpointNode> { it.latencyMs == null }
                .thenBy { it.latencyMs ?: Int.MAX_VALUE }
            )
          )
        }
      }
    }

  private fun probeHostRtt(host: String, timeoutMs: Int): Int? {
    return try {
      val resolved = InetAddress.getByName(host)
      val start = System.nanoTime()
      Socket().use { socket ->
        try {
          socket.connect(InetSocketAddress(resolved, 443), timeoutMs)
          ((System.nanoTime() - start) / 1_000_000L).toInt().coerceAtLeast(1)
        } catch (_: ConnectException) {
          // Immediate TCP RST still proves the host is reachable and measures true network RTT
          ((System.nanoTime() - start) / 1_000_000L).toInt().coerceAtLeast(1)
        } catch (_: SocketTimeoutException) {
          null
        }
      }
    } catch (_: Throwable) {
      null
    }
  }
}
