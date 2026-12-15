package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.example.data.CloudflareEndpointNode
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
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ServersScreen(
  uiState: VpnUiState,
  onSelectNode: (CloudflareEndpointNode) -> Unit,
  onScanNodes: () -> Unit,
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
          .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "سرورهای کلادفلر",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
          )
          Text(
            text = "اسکن و انتخاب کم‌تأخیرترین گره Edge",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
        }

        Button(
          onClick = onScanNodes,
          enabled = !uiState.isScanningNodes,
          modifier = Modifier.testTag("scan_servers_button").minimumInteractiveComponentSize(),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = CloudflareAmber,
              contentColor = ObsidianBg,
            ),
          shape = RoundedCornerShape(14.dp),
        ) {
          if (uiState.isScanningNodes) {
            CircularProgressIndicator(
              modifier = Modifier.size(16.dp),
              strokeWidth = 2.dp,
              color = ObsidianBg,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("در حال اسکن", style = MaterialTheme.typography.labelLarge)
          } else {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("اسکن سرعت", style = MaterialTheme.typography.labelLarge)
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(uiState.nodes, key = { it.id }) { node ->
          val isSelected =
            (uiState.settings.autoPickFastest && node.isAuto) ||
              (!uiState.settings.autoPickFastest && uiState.settings.selectedNodeId == node.id)

          ServerNodeCard(
            node = node,
            isSelected = isSelected,
            onClick = { onSelectNode(node) },
          )
        }
      }
    }
  }
}

@Composable
private fun ServerNodeCard(
  node: CloudflareEndpointNode,
  isSelected: Boolean,
  onClick: () -> Unit,
) {
  Card(
    modifier =
      Modifier
        .fillMaxWidth()
        .testTag("server_node_${node.id}")
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = onClick),
    colors =
      CardDefaults.cardColors(
        containerColor = if (isSelected) ObsidianSurfaceElevated else ObsidianSurface
      ),
    border =
      BorderStroke(
        width = if (isSelected) 1.5.dp else 1.dp,
        color = if (isSelected) ElectricCyan else ObsidianOutline,
      ),
    shape = RoundedCornerShape(18.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
              if (node.isAuto) CloudflareAmber.copy(alpha = 0.16f)
              else ObsidianBg.copy(alpha = 0.55f)
            ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (node.isAuto) Icons.Rounded.AutoAwesome else Icons.Rounded.Dns,
          contentDescription = null,
          tint = if (node.isAuto) CloudflareAmberBright else ElectricCyan,
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = node.nameFa,
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
          Text(
            text = node.regionLabel,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 11.sp,
            color = TextSecondary,
          )
        }
      }

      LatencyBadge(node = node)

      if (isSelected) {
        Spacer(modifier = Modifier.width(10.dp))
        Icon(
          imageVector = Icons.Rounded.CheckCircle,
          contentDescription = "سرور انتخاب شده",
          tint = ElectricCyan,
        )
      }
    }
  }
}

@Composable
private fun LatencyBadge(node: CloudflareEndpointNode) {
  if (node.isChecking) {
    CircularProgressIndicator(
      modifier = Modifier.size(18.dp),
      strokeWidth = 2.dp,
      color = ElectricCyan,
    )
    return
  }

  val latency = node.latencyMs
  val (text, color) =
    when {
      latency == null -> "تست نشده" to TextMuted
      latency < 95 -> "$latency ms" to EmeraldConnected
      latency < 190 -> "$latency ms" to CloudflareAmberBright
      else -> "$latency ms" to CoralError
    }

  Surface(
    shape = RoundedCornerShape(10.dp),
    color = color.copy(alpha = 0.14f),
  ) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
      Text(
        text = text,
        fontFamily = if (latency != null) JetBrainsMonoFamily else MaterialTheme.typography.labelMedium.fontFamily,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = color,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      )
    }
  }
}
