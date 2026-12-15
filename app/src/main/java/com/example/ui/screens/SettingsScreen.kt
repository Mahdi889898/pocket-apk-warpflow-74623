package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DnsMode
import com.example.data.VpnUiState
import com.example.ui.theme.CloudflareAmber
import com.example.ui.theme.CloudflareAmberBright
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldConnected
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
  uiState: VpnUiState,
  onSelectDnsMode: (DnsMode) -> Unit,
  onSelectMtu: (Int) -> Unit,
  onToggleIpv6: (Boolean) -> Unit,
  onResetKeys: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.fillMaxSize().background(ObsidianBg),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 600.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
      Text(
        text = "تنظیمات تونل",
        style = MaterialTheme.typography.headlineMedium,
        color = TextPrimary,
      )
      Text(
        text = "پیکربندی DNS کلادفلر و پارامترهای WireGuard",
        style = MaterialTheme.typography.bodyMedium,
        color = TextSecondary,
      )

      Spacer(modifier = Modifier.height(18.dp))

      // DNS Selection Section
      SectionHeader(
        icon = Icons.Rounded.Security,
        title = "DNS هوشمند کلادفلر",
        tint = ElectricCyan,
      )
      Spacer(modifier = Modifier.height(10.dp))

      Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, ObsidianOutline),
        shape = RoundedCornerShape(20.dp),
      ) {
        Column(modifier = Modifier.padding(8.dp)) {
          DnsMode.entries.forEach { mode ->
            val selected = uiState.settings.dnsMode == mode
            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .testTag("dns_mode_${mode.id}")
                  .clip(RoundedCornerShape(14.dp))
                  .background(if (selected) ObsidianSurfaceElevated else ObsidianSurface)
                  .clickable { onSelectDnsMode(mode) }
                  .padding(horizontal = 12.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector =
                  if (selected) Icons.Rounded.RadioButtonChecked
                  else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) ElectricCyan else TextSecondary,
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = mode.titleFa,
                  style = MaterialTheme.typography.titleMedium,
                  color = TextPrimary,
                )
                Text(
                  text = mode.subtitleFa,
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextSecondary,
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // MTU & Routing Section
      SectionHeader(
        icon = Icons.Rounded.Tune,
        title = "بهینه‌سازی بسته و مسیر",
        tint = CloudflareAmberBright,
      )
      Spacer(modifier = Modifier.height(10.dp))

      Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, ObsidianOutline),
        shape = RoundedCornerShape(20.dp),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Text(
            text = "اندازه بسته (MTU)",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
          )
          Text(
            text = "مقدار ۱۲۸۰ برای اینترنت موبایل و جلوگیری از افت سرعت پایدارترین گزینه است.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
          Spacer(modifier = Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            val presets = listOf(1280 to "۱۲۸۰ (بهینه)", 1360 to "۱۳۶۰ (متعادل)", 1420 to "۱۴۲۰ (حداکثر)")
            presets.forEach { (mtuVal, label) ->
              val active = uiState.settings.mtu == mtuVal
              Card(
                modifier =
                  Modifier
                    .weight(1f)
                    .testTag("mtu_$mtuVal")
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectMtu(mtuVal) },
                colors =
                  CardDefaults.cardColors(
                    containerColor = if (active) CloudflareAmber.copy(alpha = 0.20f) else ObsidianSurfaceElevated
                  ),
                border =
                  BorderStroke(
                    1.dp,
                    if (active) CloudflareAmber else ObsidianOutline,
                  ),
                shape = RoundedCornerShape(14.dp),
              ) {
                Box(
                  modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) CloudflareAmberBright else TextPrimary,
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "مسیریابی IPv6",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
              )
              Text(
                text = "در شبکه‌هایی که از IPv6 پشتیبانی نمی‌کنند خاموش بگذارید.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
              checked = uiState.settings.enableIpv6,
              onCheckedChange = onToggleIpv6,
              modifier = Modifier.testTag("ipv6_switch"),
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = ObsidianBg,
                  checkedTrackColor = ElectricCyan,
                ),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      // WireGuard Key Management
      SectionHeader(
        icon = Icons.Rounded.Key,
        title = "کلید اختصاصی WireGuard",
        tint = EmeraldConnected,
      )
      Spacer(modifier = Modifier.height(10.dp))

      Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, ObsidianOutline),
        shape = RoundedCornerShape(20.dp),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "وضعیت پروفایل WARP",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
              Text(
                text = if (uiState.hasRegisteredAccount) "ACTIVE KEY" else "PENDING",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (uiState.hasRegisteredAccount) EmeraldConnected else CloudflareAmberBright,
              )
            }
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "اگر اختلال یا کندی غیرعادی دارید، می‌توانید یک کلید تازه از سرور کلادفلر دریافت کنید.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
          Spacer(modifier = Modifier.height(12.dp))
          OutlinedButton(
            onClick = onResetKeys,
            modifier = Modifier.fillMaxWidth().testTag("reset_keys_button").minimumInteractiveComponentSize(),
            border = BorderStroke(1.dp, ObsidianOutline),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = CloudflareAmberBright),
            shape = RoundedCornerShape(14.dp),
          ) {
            Text(
              text = "بازسازی کلید جدید کلادفلر",
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}

@Composable
private fun SectionHeader(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  tint: androidx.compose.ui.graphics.Color,
) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Icon(imageVector = icon, contentDescription = null, tint = tint)
    Spacer(modifier = Modifier.width(8.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      color = TextPrimary,
    )
  }
}
