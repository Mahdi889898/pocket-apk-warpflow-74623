package com.example.vpn

import android.content.Context
import android.content.Intent
import com.example.data.AppSettings
import com.example.data.CloudflareEndpointNode
import com.example.data.ConnectionState
import com.example.data.DnsMode
import com.example.data.SpeedTestState
import com.example.data.VpnUiState
import com.example.data.WarpAccount
import com.example.data.WarpPreferencesRepository
import com.example.data.defaultCloudflareNodes
import com.example.network.CloudflareWarpClient
import com.example.network.EndpointScanner
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import com.wireguard.config.InetEndpoint
import com.wireguard.config.InetNetwork
import com.wireguard.config.Interface
import com.wireguard.config.Peer
import com.wireguard.crypto.KeyPair
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WarpVpnManager private constructor(private val appContext: Context) {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val repository = WarpPreferencesRepository(appContext)
  private val warpClient = CloudflareWarpClient()
  private val scanner = EndpointScanner()
  private val goBackend: GoBackend by lazy { GoBackend(appContext) }

  private val _uiState = MutableStateFlow(VpnUiState())
  val uiState: StateFlow<VpnUiState> = _uiState.asStateFlow()

  private var activeJob: Job? = null
  private var telemetryJob: Job? = null

  private val tunnel =
    object : Tunnel {
      override fun getName(): String = "warpflow"

      override fun onStateChange(newState: Tunnel.State) {
        if (newState == Tunnel.State.DOWN && _uiState.value.connectionState == ConnectionState.CONNECTED) {
          handleExternalDisconnect()
        }
      }
    }

  init {
    scope.launch {
      repository.settingsFlow.collect { settings ->
        _uiState.update { state ->
          val nodeName = resolveNodeName(state.nodes, settings.selectedNodeId, settings.autoPickFastest)
          state.copy(settings = settings, activeNodeName = nodeName)
        }
      }
    }
    scope.launch {
      repository.accountFlow.collect { account ->
        _uiState.update { it.copy(hasRegisteredAccount = account != null) }
      }
    }
  }

  fun prepareVpnIntent(): Intent? = GoBackend.VpnService.prepare(appContext)

  fun clearError() {
    _uiState.update { it.copy(errorMessage = null) }
  }

  fun toggleConnection() {
    val current = _uiState.value.connectionState
    when (current) {
      ConnectionState.DISCONNECTED -> connect()
      ConnectionState.CONNECTED,
      ConnectionState.REGISTERING,
      ConnectionState.SCANNING,
      ConnectionState.CONNECTING -> disconnect()
      ConnectionState.DISCONNECTING -> Unit
    }
  }

  fun connect() {
    if (_uiState.value.connectionState != ConnectionState.DISCONNECTED) return
    activeJob?.cancel()
    activeJob =
      scope.launch {
        try {
          _uiState.update { it.copy(errorMessage = null) }

          // 1. Ensure registered Cloudflare WARP account
          var account = repository.getAccount()
          if (account == null) {
            _uiState.update { it.copy(connectionState = ConnectionState.REGISTERING) }
            val keyPair = withContext(Dispatchers.Default) { KeyPair() }
            val regResult =
              warpClient.registerNewDevice(
                publicKey = keyPair.publicKey.toBase64(),
                privateKey = keyPair.privateKey.toBase64(),
              )
            account =
              regResult.getOrElse { err ->
                _uiState.update {
                  it.copy(
                    connectionState = ConnectionState.DISCONNECTED,
                    errorMessage = "خطا در دریافت کلید از کلادفلر: ${err.localizedMessage ?: "اتصال اینترنت را بررسی کنید"}",
                  )
                }
                return@launch
              }
            repository.saveAccount(account)
          }

          val settings = repository.getSettings()
          val currentNodes = _uiState.value.nodes

          // 2. Pick optimal Cloudflare endpoint(s)
          val candidateEndpoints = buildCandidateEndpoints(settings, currentNodes, account)

          _uiState.update {
            it.copy(
              connectionState = ConnectionState.CONNECTING,
              activeEndpoint = candidateEndpoints.first(),
            )
          }

          // 3. Establish WireGuard tunnel with automatic failover if handshake/traffic stalls
          var connected = false
          var lastException: Throwable? = null

          for ((index, endpoint) in candidateEndpoints.withIndex()) {
            try {
              val config = buildWireGuardConfig(account, settings, endpoint)
              _uiState.update {
                it.copy(
                  connectionState = ConnectionState.CONNECTING,
                  activeEndpoint = endpoint,
                )
              }

              withContext(Dispatchers.IO) {
                goBackend.setState(tunnel, Tunnel.State.UP, config)
              }
              warpClient.resetConnections()

              VpnForegroundService.startOrUpdate(
                appContext,
                title = "WarpFlow • در حال بررسی تونل…",
                subtitle = endpoint,
              )

              // Verify real tunnel traffic / handshake by waiting briefly and checking trace
              val verifiedTrace = verifyTunnelConnectivity(endpoint)
              if (verifiedTrace != null) {
                connected = true
                _uiState.update {
                  it.copy(
                    connectionState = ConnectionState.CONNECTED,
                    connectedSinceMs = System.currentTimeMillis(),
                    activeEndpoint = endpoint,
                    activeColo = verifiedTrace.colo,
                    publicIp = verifiedTrace.ip,
                    warpActive = verifiedTrace.warpStatus.equals("on", ignoreCase = true) ||
                      verifiedTrace.warpStatus.equals("plus", ignoreCase = true),
                    lastPingMs = verifiedTrace.pingMs,
                  )
                }
                VpnForegroundService.startOrUpdate(
                  appContext,
                  title = "متصل به کلادفلر (${verifiedTrace.colo})",
                  subtitle = "${verifiedTrace.ip} • پینگ ${verifiedTrace.pingMs} ms",
                )
                startTelemetryLoop()
                break
              } else {
                // If user manually picked a specific node (and autoPickFastest is false), still check if WireGuard RX increased
                val rxBytes = withContext(Dispatchers.IO) { goBackend.getStatistics(tunnel).totalRx() }
                if (rxBytes > 0L) {
                  connected = true
                  _uiState.update {
                    it.copy(
                      connectionState = ConnectionState.CONNECTED,
                      connectedSinceMs = System.currentTimeMillis(),
                      activeEndpoint = endpoint,
                      warpActive = true,
                    )
                  }
                  VpnForegroundService.startOrUpdate(
                    appContext,
                    title = "متصل به کلادفلر",
                    subtitle = endpoint,
                  )
                  startTelemetryLoop()
                  break
                } else if (index < candidateEndpoints.lastIndex) {
                  withContext(Dispatchers.IO) {
                    runCatching { goBackend.setState(tunnel, Tunnel.State.DOWN, null) }
                  }
                }
              }
            } catch (t: Throwable) {
              lastException = t
              withContext(Dispatchers.IO) {
                runCatching { goBackend.setState(tunnel, Tunnel.State.DOWN, null) }
              }
            }
          }

          if (!connected) {
            withContext(Dispatchers.IO) {
              runCatching { goBackend.setState(tunnel, Tunnel.State.DOWN, null) }
            }
            VpnForegroundService.stop(appContext)
            _uiState.update {
              it.copy(
                connectionState = ConnectionState.DISCONNECTED,
                connectedSinceMs = null,
                activeEndpoint = null,
                errorMessage = lastException?.localizedMessage
                  ?: "برقراری هندشیک با سرور کلادفلر انجام نشد. اینترنت یا مجوز VPN را بررسی کنید.",
              )
            }
          }
        } catch (t: Throwable) {
          VpnForegroundService.stop(appContext)
          _uiState.update {
            it.copy(
              connectionState = ConnectionState.DISCONNECTED,
              connectedSinceMs = null,
              errorMessage = t.localizedMessage ?: "خطای غیرمنتظره در اتصال VPN",
            )
          }
        }
      }
  }

  private suspend fun buildCandidateEndpoints(
    settings: AppSettings,
    currentNodes: List<CloudflareEndpointNode>,
    account: WarpAccount,
  ): List<String> {
    if (!settings.autoPickFastest && settings.selectedNodeId != "auto") {
      val chosen = currentNodes.firstOrNull { it.id == settings.selectedNodeId }
      if (chosen != null) {
        return listOf(chosen.endpointString, account.defaultEndpoint, "engage.cloudflareclient.com:2408").distinct()
      }
    }

    _uiState.update { it.copy(connectionState = ConnectionState.SCANNING, isScanningNodes = true) }
    val scanned = scanner.scanAll(currentNodes)
    _uiState.update { it.copy(nodes = scanned, isScanningNodes = false) }

    val reachableSorted =
      scanned
        .filter { !it.isAuto && it.latencyMs != null }
        .sortedBy { it.latencyMs }
        .map { it.endpointString }

    val fallbacks =
      listOf(
        account.defaultEndpoint,
        "engage.cloudflareclient.com:2408",
        "162.159.192.1:2408",
        "162.159.193.1:2408",
        "188.114.96.1:2408",
        "162.159.192.1:500",
        "162.159.193.10:1701",
        "162.159.192.10:4500",
      )

    return (reachableSorted + fallbacks).distinct().take(6)
  }

  private suspend fun verifyTunnelConnectivity(endpoint: String): com.example.network.CloudflareTraceResult? {
    // Give WireGuard 500ms to bring up TUN routes, then attempt Cloudflare trace verification
    delay(550)
    val firstTry = warpClient.fetchCloudflareTrace().getOrNull()
    if (firstTry != null) return firstTry

    delay(1200)
    val secondTry = warpClient.fetchCloudflareTrace().getOrNull()
    if (secondTry != null) return secondTry

    // Check if UDP packets are flowing at WireGuard level even if HTTP trace was slow
    val rx = withContext(Dispatchers.IO) { runCatching { goBackend.getStatistics(tunnel).totalRx() }.getOrDefault(0L) }
    if (rx > 0L) {
      return warpClient.fetchCloudflareTrace().getOrNull()
    }
    return null
  }

  fun disconnect() {
    activeJob?.cancel()
    telemetryJob?.cancel()
    scope.launch {
      _uiState.update { it.copy(connectionState = ConnectionState.DISCONNECTING) }
      withContext(Dispatchers.IO) {
        runCatching { goBackend.setState(tunnel, Tunnel.State.DOWN, null) }
      }
      warpClient.resetConnections()
      VpnForegroundService.stop(appContext)
      _uiState.update {
        it.copy(
          connectionState = ConnectionState.DISCONNECTED,
          rxBytesPerSec = 0L,
          txBytesPerSec = 0L,
          totalRxBytes = 0L,
          totalTxBytes = 0L,
          connectedSinceMs = null,
          activeEndpoint = null,
          activeColo = null,
          publicIp = null,
          warpActive = false,
          lastPingMs = null,
        )
      }
    }
  }

  private fun handleExternalDisconnect() {
    telemetryJob?.cancel()
    VpnForegroundService.stop(appContext)
    _uiState.update {
      it.copy(
        connectionState = ConnectionState.DISCONNECTED,
        rxBytesPerSec = 0L,
        txBytesPerSec = 0L,
        connectedSinceMs = null,
        activeEndpoint = null,
        activeColo = null,
        publicIp = null,
        warpActive = false,
      )
    }
  }

  private fun startTelemetryLoop() {
    telemetryJob?.cancel()
    telemetryJob =
      scope.launch {
        var prevRx = 0L
        var prevTx = 0L
        var tick = 0
        while (isActive && _uiState.value.connectionState == ConnectionState.CONNECTED) {
          val stats = withContext(Dispatchers.IO) { runCatching { goBackend.getStatistics(tunnel) }.getOrNull() }
          if (stats != null) {
            val rx = stats.totalRx()
            val tx = stats.totalTx()
            val rxDelta = if (tick == 0 || rx < prevRx) 0L else (rx - prevRx)
            val txDelta = if (tick == 0 || tx < prevTx) 0L else (tx - prevTx)
            prevRx = rx
            prevTx = tx
            _uiState.update {
              it.copy(
                rxBytesPerSec = rxDelta,
                txBytesPerSec = txDelta,
                totalRxBytes = rx,
                totalTxBytes = tx,
              )
            }
            if (tick % 2 == 1) {
              val state = _uiState.value
              val coloText = state.activeColo?.let { " ($it)" }.orEmpty()
              VpnForegroundService.startOrUpdate(
                appContext,
                title = "متصل به کلادفلر$coloText",
                subtitle = "↓ ${formatRate(rxDelta)}  •  ↑ ${formatRate(txDelta)}",
              )
            }
          }
          tick++
          delay(1000L)
        }
      }
  }

  fun scanNodes() {
    if (_uiState.value.isScanningNodes) return
    scope.launch {
      _uiState.update {
        it.copy(
          isScanningNodes = true,
          nodes = it.nodes.map { node -> node.copy(isChecking = true) },
        )
      }
      val scanned = scanner.scanAll(_uiState.value.nodes)
      _uiState.update {
        it.copy(
          isScanningNodes = false,
          nodes = scanned,
          activeNodeName = resolveNodeName(scanned, it.settings.selectedNodeId, it.settings.autoPickFastest),
        )
      }
    }
  }

  fun selectNode(node: CloudflareEndpointNode) {
    scope.launch {
      val auto = node.isAuto
      repository.updateSelectedNode(node.id, auto)
      _uiState.update {
        it.copy(
          activeNodeName = node.nameFa,
        )
      }
      if (_uiState.value.connectionState == ConnectionState.CONNECTED) {
        disconnect()
        delay(350)
        connect()
      }
    }
  }

  fun updateDnsMode(mode: DnsMode) {
    scope.launch {
      repository.updateDnsMode(mode)
    }
  }

  fun updateMtu(mtu: Int) {
    scope.launch {
      repository.updateMtu(mtu)
    }
  }

  fun updateEnableIpv6(enabled: Boolean) {
    scope.launch {
      repository.updateEnableIpv6(enabled)
    }
  }

  fun resetWarpKeys() {
    scope.launch {
      if (_uiState.value.connectionState != ConnectionState.DISCONNECTED) {
        disconnect()
        delay(300)
      }
      repository.clearAccount()
      _uiState.update {
        it.copy(
          hasRegisteredAccount = false,
          nodes = defaultCloudflareNodes(),
          errorMessage = null,
        )
      }
    }
  }

  fun runSpeedTest() {
    if (_uiState.value.speedTest.isRunning) return
    scope.launch {
      _uiState.update {
        it.copy(speedTest = SpeedTestState(isRunning = true))
      }
      val result = warpClient.runSpeedBenchmark()
      result
        .onSuccess { res ->
          _uiState.update {
            it.copy(
              lastPingMs = res.pingMs,
              speedTest =
                SpeedTestState(
                  isRunning = false,
                  pingMs = res.pingMs,
                  jitterMs = res.jitterMs,
                  downloadMbps = res.downloadMbps,
                ),
            )
          }
        }
        .onFailure { err ->
          _uiState.update {
            it.copy(
              speedTest =
                SpeedTestState(
                  isRunning = false,
                  errorMessage = err.localizedMessage ?: "آزمون سرعت ناموفق بود",
                ),
            )
          }
        }
    }
  }

  private fun buildWireGuardConfig(
    account: WarpAccount,
    settings: AppSettings,
    endpointHostPort: String,
  ): Config {
    val addresses =
      if (settings.enableIpv6 && account.ipv6Address.isNotBlank()) {
        "${account.ipv4Address}/32, ${account.ipv6Address}/128"
      } else {
        "${account.ipv4Address}/32"
      }

    val interfaceBuilder =
      Interface.Builder()
        .parsePrivateKey(account.privateKey)
        .parseAddresses(addresses)
        .parseDnsServers(settings.dnsMode.serversCsv)
        .setMtu(settings.mtu)

    val peerBuilder =
      Peer.Builder()
        .parsePublicKey(account.peerPublicKey)
        .setEndpoint(InetEndpoint.parse(endpointHostPort))
        .addAllowedIp(InetNetwork.parse("0.0.0.0/0"))
        .setPersistentKeepalive(25)

    if (settings.enableIpv6 && account.ipv6Address.isNotBlank()) {
      peerBuilder.addAllowedIp(InetNetwork.parse("::/0"))
    }

    return Config.Builder()
      .setInterface(interfaceBuilder.build())
      .addPeer(peerBuilder.build())
      .build()
  }

  private fun resolveNodeName(
    nodes: List<CloudflareEndpointNode>,
    selectedNodeId: String,
    autoPickFastest: Boolean,
  ): String {
    if (autoPickFastest || selectedNodeId == "auto") {
      return "خودکار (سریع‌ترین سرور کلادفلر)"
    }
    return nodes.firstOrNull { it.id == selectedNodeId }?.nameFa ?: "کلادفلر انی‌کست اصلی"
  }

  private fun formatRate(bytesPerSec: Long): String {
    return when {
      bytesPerSec >= 1_000_000 -> String.format("%.1f MB/s", bytesPerSec / 1_000_000.0)
      bytesPerSec >= 1_000 -> String.format("%.0f KB/s", bytesPerSec / 1_000.0)
      else -> "$bytesPerSec B/s"
    }
  }

  companion object {
    @Volatile private var instance: WarpVpnManager? = null

    fun getInstance(context: Context): WarpVpnManager {
      return instance
        ?: synchronized(this) {
          instance ?: WarpVpnManager(context.applicationContext).also { instance = it }
        }
    }
  }
}
