package com.example.network

import com.example.data.WarpAccount
import java.io.IOException
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

data class CloudflareTraceResult(
  val ip: String,
  val colo: String,
  val loc: String,
  val warpStatus: String,
  val pingMs: Int,
)

data class SpeedBenchmarkResult(
  val pingMs: Int,
  val jitterMs: Int,
  val downloadMbps: Double,
)

class CloudflareWarpClient {

  private val client =
    OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .writeTimeout(12, TimeUnit.SECONDS)
      .retryOnConnectionFailure(true)
      .build()

  private val jsonMediaType = "application/json; charset=UTF-8".toMediaType()

  fun resetConnections() {
    client.connectionPool.evictAll()
  }

  suspend fun registerNewDevice(
    publicKey: String,
    privateKey: String,
  ): Result<WarpAccount> =
    withContext(Dispatchers.IO) {
      val apiVersions = listOf("v0a2483", "v0a2158", "v0i1909051800")
      var lastError: Throwable? = null

      for (version in apiVersions) {
        try {
          val account = registerWithVersion(version, publicKey, privateKey)
          return@withContext Result.success(account)
        } catch (t: Throwable) {
          lastError = t
        }
      }
      Result.failure(lastError ?: IOException("ثبت دستگاه در سرور کلادفلر ناموفق بود"))
    }

  private fun registerWithVersion(
    version: String,
    publicKey: String,
    privateKey: String,
  ): WarpAccount {
    val tos = DateTimeFormatter.ISO_INSTANT.format(Instant.now())
    val payload =
      JSONObject()
        .put("key", publicKey)
        .put("install_id", "")
        .put("fcm_token", "")
        .put("tos", tos)
        .put("model", "Android")
        .put("type", "Android")
        .put("locale", "en_US")
        .toString()

    val regUrl = "https://api.cloudflareclient.com/$version/reg"
    val request =
      Request.Builder()
        .url(regUrl)
        .post(payload.toRequestBody(jsonMediaType))
        .header("CF-Client-Version", "a-6.21-2483")
        .header("User-Agent", "okhttp/3.12.1")
        .header("Accept", "application/json")
        .build()

    val bodyStr =
      client.newCall(request).execute().use { resp ->
        val raw = resp.body?.string().orEmpty()
        if (!resp.isSuccessful || raw.isBlank()) {
          throw IOException("Cloudflare registration HTTP ${resp.code}")
        }
        raw
      }

    val json = JSONObject(bodyStr)
    val deviceId = json.getString("id")
    val token = json.getString("token")

    // Explicitly enable WARP mode on the registered device token
    val finalJson =
      runCatching {
        val patchPayload = JSONObject().put("warp_enabled", true).toString()
        val patchReq =
          Request.Builder()
            .url("$regUrl/$deviceId")
            .patch(patchPayload.toRequestBody(jsonMediaType))
            .header("Authorization", "Bearer $token")
            .header("CF-Client-Version", "a-6.21-2483")
            .header("User-Agent", "okhttp/3.12.1")
            .build()
        client.newCall(patchReq).execute().use { patchResp ->
          val patchRaw = patchResp.body?.string().orEmpty()
          if (patchResp.isSuccessful && patchRaw.isNotBlank()) JSONObject(patchRaw) else json
        }
      }
        .getOrElse { json }

    val configObj =
      finalJson.optJSONObject("config") ?: json.getJSONObject("config")
    val ifaceObj = configObj.getJSONObject("interface")
    val addressesObj = ifaceObj.getJSONObject("addresses")
    val ipv4 = addressesObj.optString("v4", "172.16.0.2").substringBefore("/")
    val ipv6 = addressesObj.optString("v6", "").substringBefore("/")
    val clientId = configObj.optString("client_id", "")

    val peersArray = configObj.getJSONArray("peers")
    val peer0 = peersArray.getJSONObject(0)
    val peerPublicKey =
      peer0.optString("public_key", "bmXOC+F1FxEMF9dyiK2H5/1SUtzH0JuVo51h2wPfgyo=")
    val endpointObj = peer0.optJSONObject("endpoint")
    val endpointHost =
      endpointObj?.optString("host")?.takeIf { it.isNotBlank() }
        ?: "engage.cloudflareclient.com:2408"

    return WarpAccount(
      privateKey = privateKey,
      publicKey = publicKey,
      deviceId = deviceId,
      token = token,
      ipv4Address = ipv4,
      ipv6Address = ipv6,
      peerPublicKey = peerPublicKey,
      defaultEndpoint = endpointHost,
      clientId = clientId,
    )
  }

  suspend fun fetchCloudflareTrace(): Result<CloudflareTraceResult> =
    withContext(Dispatchers.IO) {
      val urls = listOf(
        "https://www.cloudflare.com/cdn-cgi/trace",
        "https://1.1.1.1/cdn-cgi/trace",
      )
      var lastError: Throwable? = null
      for (url in urls) {
        try {
          val start = System.nanoTime()
          val req =
            Request.Builder()
              .url(url)
              .get()
              .header("Cache-Control", "no-cache")
              .build()
          val body =
            client.newCall(req).execute().use { resp ->
              if (!resp.isSuccessful) throw IOException("Trace HTTP ${resp.code}")
              resp.body?.string().orEmpty()
            }
          val rttMs = ((System.nanoTime() - start) / 1_000_000L).toInt().coerceAtLeast(1)
          val map =
            body
              .lineSequence()
              .mapNotNull { line ->
                val idx = line.indexOf('=')
                if (idx > 0) line.substring(0, idx).trim() to line.substring(idx + 1).trim()
                else null
              }
              .toMap()

          if (map["ip"] != null) {
            return@withContext Result.success(
              CloudflareTraceResult(
                ip = map["ip"].orEmpty(),
                colo = map["colo"].orEmpty().ifBlank { "CF" },
                loc = map["loc"].orEmpty(),
                warpStatus = map["warp"].orEmpty().ifBlank { "off" },
                pingMs = rttMs,
              )
            )
          }
        } catch (t: Throwable) {
          lastError = t
        }
      }
      Result.failure(lastError ?: IOException("بررسی وضعیت کلادفلر ناموفق بود"))
    }

  suspend fun runSpeedBenchmark(): Result<SpeedBenchmarkResult> =
    withContext(Dispatchers.IO) {
      try {
        val pings = mutableListOf<Int>()
        repeat(4) { attempt ->
          val t0 = System.nanoTime()
          val req =
            Request.Builder()
              .url("https://cp.cloudflare.com/generate_204")
              .get()
              .header("Cache-Control", "no-cache")
              .build()
          client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful && resp.code != 204) {
              throw IOException("Ping HTTP ${resp.code}")
            }
          }
          val ms = ((System.nanoTime() - t0) / 1_000_000L).toInt().coerceAtLeast(1)
          // Discard first TLS handshake cold sample if we have more samples
          if (attempt > 0) pings.add(ms)
        }
        val avgPing = pings.average().toInt().coerceAtLeast(1)
        val jitter =
          if (pings.size >= 2) {
            pings.zipWithNext { a, b -> abs(a - b) }.average().toInt()
          } else 0

        val downloadBytes = 2_500_000L
        val dlReq =
          Request.Builder()
            .url("https://speed.cloudflare.com/__down?bytes=$downloadBytes")
            .get()
            .header("Cache-Control", "no-cache")
            .build()

        val dlStart = System.nanoTime()
        var totalRead = 0L
        client.newCall(dlReq).execute().use { resp ->
          if (!resp.isSuccessful) throw IOException("Download HTTP ${resp.code}")
          val stream = resp.body?.byteStream() ?: throw IOException("Empty speed test stream")
          val buffer = ByteArray(16 * 1024)
          while (true) {
            val read = stream.read(buffer)
            if (read == -1) break
            totalRead += read
          }
        }
        val elapsedSec = ((System.nanoTime() - dlStart) / 1_000_000_000.0).coerceAtLeast(0.05)
        val mbps = (totalRead * 8.0) / (elapsedSec * 1_000_000.0)

        Result.success(
          SpeedBenchmarkResult(
            pingMs = avgPing,
            jitterMs = jitter,
            downloadMbps = mbps,
          )
        )
      } catch (t: Throwable) {
        Result.failure(t)
      }
    }
}
