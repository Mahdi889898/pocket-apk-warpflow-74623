package com.example.data

enum class ConnectionState {
  DISCONNECTED,
  REGISTERING,
  SCANNING,
  CONNECTING,
  CONNECTED,
  DISCONNECTING,
}

enum class DnsMode(
  val id: String,
  val titleFa: String,
  val subtitleFa: String,
  val serversCsv: String,
) {
  STANDARD(
    id = "standard",
    titleFa = "کلادفلر استاندارد (1.1.1.1)",
    subtitleFa = "حداکثر سرعت و کمترین تأخیر",
    serversCsv = "1.1.1.1, 1.0.0.1",
  ),
  SECURITY(
    id = "security",
    titleFa = "محافظت امنیتی (1.1.1.2)",
    subtitleFa = "مسدودسازی بدافزارها و فیشینگ",
    serversCsv = "1.1.1.2, 1.0.0.2",
  ),
  FAMILY(
    id = "family",
    titleFa = "محافظت خانواده (1.1.1.3)",
    subtitleFa = "مسدودسازی بدافزار و محتوای نامناسب",
    serversCsv = "1.1.1.3, 1.0.0.3",
  );

  companion object {
    fun fromId(id: String): DnsMode = entries.firstOrNull { it.id == id } ?: STANDARD
  }
}

data class WarpAccount(
  val privateKey: String,
  val publicKey: String,
  val deviceId: String,
  val token: String,
  val ipv4Address: String,
  val ipv6Address: String,
  val peerPublicKey: String,
  val defaultEndpoint: String,
  val clientId: String = "",
)

data class CloudflareEndpointNode(
  val id: String,
  val nameFa: String,
  val regionLabel: String,
  val host: String,
  val port: Int,
  val latencyMs: Int? = null,
  val isAuto: Boolean = false,
  val isChecking: Boolean = false,
) {
  val endpointString: String
    get() = "$host:$port"
}

data class AppSettings(
  val dnsMode: DnsMode = DnsMode.STANDARD,
  val mtu: Int = 1280,
  val autoPickFastest: Boolean = true,
  val selectedNodeId: String = "auto",
  val enableIpv6: Boolean = false,
)

data class SpeedTestState(
  val isRunning: Boolean = false,
  val pingMs: Int? = null,
  val jitterMs: Int? = null,
  val downloadMbps: Double? = null,
  val errorMessage: String? = null,
)

data class VpnUiState(
  val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
  val rxBytesPerSec: Long = 0L,
  val txBytesPerSec: Long = 0L,
  val totalRxBytes: Long = 0L,
  val totalTxBytes: Long = 0L,
  val connectedSinceMs: Long? = null,
  val activeEndpoint: String? = null,
  val activeNodeName: String = "انتخاب خودکار سریع‌ترین سرور",
  val activeColo: String? = null,
  val publicIp: String? = null,
  val warpActive: Boolean = false,
  val lastPingMs: Int? = null,
  val isScanningNodes: Boolean = false,
  val nodes: List<CloudflareEndpointNode> = defaultCloudflareNodes(),
  val settings: AppSettings = AppSettings(),
  val hasRegisteredAccount: Boolean = false,
  val errorMessage: String? = null,
  val speedTest: SpeedTestState = SpeedTestState(),
)

fun defaultCloudflareNodes(): List<CloudflareEndpointNode> =
  listOf(
    CloudflareEndpointNode(
      id = "auto",
      nameFa = "خودکار (سریع‌ترین سرور کلادفلر)",
      regionLabel = "Smart Anycast",
      host = "engage.cloudflareclient.com",
      port = 2408,
      isAuto = true,
    ),
    CloudflareEndpointNode(
      id = "cf_engage_2408",
      nameFa = "کلادفلر انی‌کست اصلی",
      regionLabel = "Anycast • UDP 2408",
      host = "engage.cloudflareclient.com",
      port = 2408,
    ),
    CloudflareEndpointNode(
      id = "cf_162_192_1_2408",
      nameFa = "گره کلادفلر Edge-A1",
      regionLabel = "162.159.192.1 • UDP 2408",
      host = "162.159.192.1",
      port = 2408,
    ),
    CloudflareEndpointNode(
      id = "cf_162_192_1_500",
      nameFa = "گره کلادفلر Edge-A2 (پورت ۵۰۰)",
      regionLabel = "162.159.192.1 • UDP 500",
      host = "162.159.192.1",
      port = 500,
    ),
    CloudflareEndpointNode(
      id = "cf_162_192_10_4500",
      nameFa = "گره کلادفلر Edge-A3 (پورت ۴۵۰۰)",
      regionLabel = "162.159.192.10 • UDP 4500",
      host = "162.159.192.10",
      port = 4500,
    ),
    CloudflareEndpointNode(
      id = "cf_162_193_1_2408",
      nameFa = "گره کلادفلر Edge-B1",
      regionLabel = "162.159.193.1 • UDP 2408",
      host = "162.159.193.1",
      port = 2408,
    ),
    CloudflareEndpointNode(
      id = "cf_162_193_10_1701",
      nameFa = "گره کلادفلر Edge-B2 (پورت ۱۷۰۱)",
      regionLabel = "162.159.193.10 • UDP 1701",
      host = "162.159.193.10",
      port = 1701,
    ),
    CloudflareEndpointNode(
      id = "cf_162_195_1_2408",
      nameFa = "گره کلادفلر Edge-C1",
      regionLabel = "162.159.195.1 • UDP 2408",
      host = "162.159.195.1",
      port = 2408,
    ),
    CloudflareEndpointNode(
      id = "cf_188_96_1_2408",
      nameFa = "گره کلادفلر Edge-D1",
      regionLabel = "188.114.96.1 • UDP 2408",
      host = "188.114.96.1",
      port = 2408,
    ),
    CloudflareEndpointNode(
      id = "cf_188_97_1_854",
      nameFa = "گره کلادفلر Edge-D2 (پورت ۸۵۴)",
      regionLabel = "188.114.97.1 • UDP 854",
      host = "188.114.97.1",
      port = 854,
    ),
    CloudflareEndpointNode(
      id = "cf_188_98_1_2408",
      nameFa = "گره کلادفلر Edge-E1",
      regionLabel = "188.114.98.1 • UDP 2408",
      host = "188.114.98.1",
      port = 2408,
    ),
    CloudflareEndpointNode(
      id = "cf_188_99_1_4500",
      nameFa = "گره کلادفلر Edge-E2 (پورت ۴۵۰۰)",
      regionLabel = "188.114.99.1 • UDP 4500",
      host = "188.114.99.1",
      port = 4500,
    ),
  )
