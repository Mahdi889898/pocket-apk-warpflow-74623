package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ConnectionState
import com.example.data.VpnUiState
import com.example.ui.theme.CloudflareAmber
import com.example.ui.theme.CloudflareAmberBright
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldConnected
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
  uiState: VpnUiState,
  onConnectClick: () -> Unit,
  onOpenServers: () -> Unit,
  onRunSpeedTest: () -> Unit,
  onDismissError: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isConnected = uiState.connectionState == ConnectionState.CONNECTED
  val isBusy =
    uiState.connectionState == ConnectionState.REGISTERING ||
      uiState.connectionState == ConnectionState.SCANNING ||
      uiState.connectionState == ConnectionState.CONNECTING ||
      uiState.connectionState == ConnectionState.DISCONNECTING

  val accentColor by
    animateColorAsState(
      targetValue =
        when {
          isConnected -> EmeraldConnected
          isBusy -> CloudflareAmber
          else -> ElectricCyan
        },
      animationSpec = tween(450),
      label = "accentColor",
    )

  var elapsedSeconds by remember { mutableLongStateOf(0L) }
  LaunchedEffect(uiState.connectedSinceMs, uiState.connectionState) {
    val start = uiState.connectedSinceMs
    if (isConnected && start != null) {
      while (true) {
        elapsedSeconds = ((System.currentTimeMillis() - start) / 1000L).coerceAtLeast(0L)
        delay(1000L)
      }
    } else {
      elapsedSeconds = 0L
    }
  }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .drawBehind {
          drawRect(
            brush =
              Brush.radialGradient(
                colors = listOf(accentColor.copy(alpha = 0.16f), ObsidianBg),
                center = center.copy(y = size.height * 0.28f),
                radius = size.maxDimension * 0.68f,
              )
          )
        },
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 600.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier =
              Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                  Brush.linearGradient(listOf(CloudflareAmber, ElectricCyan))
                ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Shield,
              contentDescription = "WarpFlow Logo",
              tint = ObsidianBg,
              modifier = Modifier.size(22.dp),
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column {
            Text(
              text = "WarpFlow",
              fontFamily = SpaceGroteskFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 20.sp,
              color = TextPrimary,
            )
            Text(
              text = "تونل پرسرعت کلادفلر",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(20.dp),
          color = ObsidianSurfaceElevated,
          border = BorderStroke(1.dp, ObsidianOutline),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Bolt,
              contentDescription = null,
              tint = CloudflareAmberBright,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "WireGuard",
              fontFamily = JetBrainsMonoFamily,
              fontSize = 11.sp,
              color = TextPrimary,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Error banner if present
      AnimatedVisibility(visible = uiState.errorMessage != null) {
        Card(
          modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
          colors = CardDefaults.cardColors(containerColor = CoralError.copy(alpha = 0.14f)),
          border = BorderStroke(1.dp, CoralError.copy(alpha = 0.45f)),
          shape = RoundedCornerShape(16.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = uiState.errorMessage.orEmpty(),
              style = MaterialTheme.typography.bodyMedium,
              color = TextPrimary,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = onDismissError,
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "بستن خطا",
                tint = TextPrimary,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // Central Connect Orb
      ConnectOrb(
        connectionState = uiState.connectionState,
        accentColor = accentColor,
        onClick = onConnectClick,
      )

      Spacer(modifier = Modifier.height(18.dp))

      // Connection Status Headline & Timer
      Text(
        text =
          when (uiState.connectionState) {
            ConnectionState.DISCONNECTED -> "آماده اتصال امن"
            ConnectionState.REGISTERING -> "در حال دریافت کلید از کلادفلر…"
            ConnectionState.SCANNING -> "در حال یافتن سریع‌ترین گره کلادفلر…"
            ConnectionState.CONNECTING -> "در حال برقراری تونل WireGuard…"
            ConnectionState.CONNECTED -> "اتصال امن برقرار است"
            ConnectionState.DISCONNECTING -> "در حال قطع اتصال…"
          },
        style = MaterialTheme.typography.headlineMedium,
        color = TextPrimary,
      )

      Spacer(modifier = Modifier.height(6.dp))

      if (isConnected) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Text(
              text = formatDuration(elapsedSeconds),
              fontFamily = JetBrainsMonoFamily,
              fontSize = 15.sp,
              color = EmeraldConnected,
              fontWeight = FontWeight.Medium,
            )
            if (uiState.publicIp != null) {
              Text(
                text = "  •  ${uiState.publicIp}",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 13.sp,
                color = TextSecondary,
              )
            }
            if (uiState.activeColo != null) {
              Text(
                text = " (${uiState.activeColo})",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 13.sp,
                color = CloudflareAmberBright,
              )
            }
          }
        }
      } else {
        Text(
          text =
            if (isBusy) "لطفاً چند لحظه صبر کنید"
            else "برای اتصال با یک لمس، دکمه بالا را بزنید",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
      }

      Spacer(modifier = Modifier.height(22.dp))

      // Live Telemetry Bento Row (Download / Upload)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        TrafficStatCard(
          title = "دانلود لحظه‌ای",
          rateBytesPerSec = uiState.rxBytesPerSec,
          totalBytes = uiState.totalRxBytes,
          icon = Icons.Rounded.ArrowDownward,
          tint = ElectricCyan,
          modifier = Modifier.weight(1f),
        )
        TrafficStatCard(
          title = "آپلود لحظه‌ای",
          rateBytesPerSec = uiState.txBytesPerSec,
          totalBytes = uiState.totalTxBytes,
          icon = Icons.Rounded.ArrowUpward,
          tint = CloudflareAmberBright,
          modifier = Modifier.weight(1f),
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Active Cloudflare Endpoint Card
      Card(
        modifier =
          Modifier
            .fillMaxWidth()
            .testTag("active_server_card")
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenServers),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, ObsidianOutline),
        shape = RoundedCornerShape(20.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(ObsidianSurfaceElevated),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (isConnected) Icons.Rounded.CloudDone else Icons.Rounded.Public,
              contentDescription = "سرور فعال",
              tint = if (isConnected) EmeraldConnected else CloudflareAmberBright,
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = uiState.activeNodeName,
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
              Text(
                text = uiState.activeEndpoint ?: "Cloudflare Anycast • DNS ${uiState.settings.dnsMode.serversCsv}",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          if (uiState.lastPingMs != null) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = EmeraldConnected.copy(alpha = 0.14f),
            ) {
              CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                  text = "${uiState.lastPingMs} ms",
                  fontFamily = JetBrainsMonoFamily,
                  fontSize = 11.sp,
                  color = EmeraldConnected,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
            }
            Spacer(modifier = Modifier.width(4.dp))
          }
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
            contentDescription = "تغییر سرور",
            tint = TextSecondary,
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Speed Test Card
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, ObsidianOutline),
        shape = RoundedCornerShape(20.dp),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Rounded.Speed,
                contentDescription = null,
                tint = ElectricCyan,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text(
                  text = "سنجش سرعت واقعی کلادفلر",
                  style = MaterialTheme.typography.titleMedium,
                  color = TextPrimary,
                )
                Text(
                  text = "اندازه‌گیری پینگ، جیتر و سرعت دانلود",
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextSecondary,
                )
              }
            }

            Button(
              onClick = onRunSpeedTest,
              enabled = !uiState.speedTest.isRunning,
              modifier = Modifier.testTag("speed_test_button").minimumInteractiveComponentSize(),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = ObsidianSurfaceElevated,
                  contentColor = ElectricCyan,
                ),
              shape = RoundedCornerShape(14.dp),
            ) {
              if (uiState.speedTest.isRunning) {
                CircularProgressIndicator(
                  modifier = Modifier.size(16.dp),
                  strokeWidth = 2.dp,
                  color = ElectricCyan,
                )
              } else {
                Text(text = "شروع تست", style = MaterialTheme.typography.labelLarge)
              }
            }
          }

          if (uiState.speedTest.downloadMbps != null || uiState.speedTest.errorMessage != null) {
            Spacer(modifier = Modifier.height(12.dp))
            if (uiState.speedTest.errorMessage != null) {
              Text(
                text = uiState.speedTest.errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = CoralError,
              )
            } else {
              CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(14.dp))
                      .background(ObsidianSurfaceElevated)
                      .padding(horizontal = 14.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  SpeedMetric("SPEED", String.format(Locale.US, "%.1f Mbps", uiState.speedTest.downloadMbps ?: 0.0), ElectricCyan)
                  SpeedMetric("PING", "${uiState.speedTest.pingMs ?: "-"} ms", EmeraldConnected)
                  SpeedMetric("JITTER", "${uiState.speedTest.jitterMs ?: 0} ms", CloudflareAmberBright)
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@Composable
private fun ConnectOrb(
  connectionState: ConnectionState,
  accentColor: Color,
  onClick: () -> Unit,
) {
  val isConnected = connectionState == ConnectionState.CONNECTED
  val isBusy =
    connectionState == ConnectionState.REGISTERING ||
      connectionState == ConnectionState.SCANNING ||
      connectionState == ConnectionState.CONNECTING ||
      connectionState == ConnectionState.DISCONNECTING

  val infiniteTransition = rememberInfiniteTransition(label = "orbPulse")
  val pulseScale by
    infiniteTransition.animateFloat(
      initialValue = 1f,
      targetValue = if (isConnected || isBusy) 1.18f else 1.05f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = if (isBusy) 900 else 1800, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "pulseScale",
    )

  val rotationProgress by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 1600, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "spin",
    )

  Box(
    modifier = Modifier.size(204.dp),
    contentAlignment = Alignment.Center,
  ) {
    // Outer halo ring
    Box(
      modifier =
        Modifier
          .size(180.dp)
          .scale(pulseScale)
          .clip(CircleShape)
          .background(accentColor.copy(alpha = if (isConnected || isBusy) 0.16f else 0.08f))
    )

    // Middle ring
    Surface(
      modifier = Modifier.size(164.dp),
      shape = CircleShape,
      color = ObsidianSurface,
      border =
        BorderStroke(
          width = 2.dp,
          brush =
            if (isBusy) {
              Brush.sweepGradient(
                listOf(accentColor, Color.Transparent, accentColor.copy(alpha = 0.4f), accentColor)
              )
            } else {
              Brush.linearGradient(
                listOf(accentColor.copy(alpha = 0.85f), ObsidianOutline)
              )
            },
        ),
      shadowElevation = 12.dp,
    ) {
      Box(
        modifier =
          Modifier
            .fillMaxSize()
            .testTag("connect_power_button")
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          if (isBusy) {
            CircularProgressIndicator(
              modifier = Modifier.size(44.dp),
              color = accentColor,
              strokeWidth = 3.dp,
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.PowerSettingsNew,
              contentDescription = if (isConnected) "قطع اتصال" else "اتصال به کلادفلر",
              tint = if (isConnected) EmeraldConnected else TextPrimary,
              modifier = Modifier.size(54.dp),
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text =
              when {
                isConnected -> "متصل"
                isBusy -> "صبر کنید"
                else -> "اتصال"
              },
            style = MaterialTheme.typography.labelLarge,
            color = if (isConnected) EmeraldConnected else TextSecondary,
          )
        }
      }
    }
    // Suppress unused variable warning for rotationProgress when idle
    if (rotationProgress < 0f) Unit
  }
}

@Composable
private fun TrafficStatCard(
  title: String,
  rateBytesPerSec: Long,
  totalBytes: Long,
  icon: ImageVector,
  tint: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
    border = BorderStroke(1.dp, ObsidianOutline),
    shape = RoundedCornerShape(20.dp),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = tint,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
          text = formatRate(rateBytesPerSec),
          fontFamily = JetBrainsMonoFamily,
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold,
          color = TextPrimary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "کل: ${formatBytes(totalBytes)}",
          style = MaterialTheme.typography.labelMedium,
          color = TextMuted,
        )
      }
    }
  }
}

@Composable
private fun SpeedMetric(label: String, value: String, color: Color) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = label,
      fontFamily = JetBrainsMonoFamily,
      fontSize = 10.sp,
      color = TextMuted,
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = value,
      fontFamily = JetBrainsMonoFamily,
      fontSize = 14.sp,
      fontWeight = FontWeight.Bold,
      color = color,
    )
  }
}

private fun formatDuration(totalSeconds: Long): String {
  val hours = totalSeconds / 3600
  val minutes = (totalSeconds % 3600) / 60
  val seconds = totalSeconds % 60
  return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}

private fun formatRate(bytesPerSec: Long): String {
  return when {
    bytesPerSec >= 1_000_000 -> String.format(Locale.US, "%.1f MB/s", bytesPerSec / 1_000_000.0)
    bytesPerSec >= 1_000 -> String.format(Locale.US, "%.0f KB/s", bytesPerSec / 1_000.0)
    else -> "$bytesPerSec B/s"
  }
}

private fun formatBytes(bytes: Long): String {
  return when {
    bytes >= 1_073_741_824 -> String.format(Locale.US, "%.2f GB", bytes / 1_073_741_824.0)
    bytes >= 1_048_576 -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1_024 -> String.format(Locale.US, "%.0f KB", bytes / 1_024.0)
    else -> "$bytes B"
  }
}
