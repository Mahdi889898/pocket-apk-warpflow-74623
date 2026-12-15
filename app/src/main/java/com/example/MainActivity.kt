package com.example

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ConnectionState
import com.example.ui.WarpViewModel
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ServersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.CloudflareAmberBright
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarpFlowTheme

enum class WarpTab(
  val labelFa: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  HOME("اتصال", Icons.Rounded.Shield, Icons.Outlined.Shield, "nav_home"),
  SERVERS("سرورها", Icons.Rounded.Dns, Icons.Outlined.Dns, "nav_servers"),
  SETTINGS("تنظیمات", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings"),
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      WarpFlowTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          WarpFlowApp()
        }
      }
    }
  }
}

@Composable
fun WarpFlowApp(viewModel: WarpViewModel = viewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  var currentTab by rememberSaveable { mutableStateOf(WarpTab.HOME) }
  val context = LocalContext.current

  val vpnConsentLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      if (result.resultCode == Activity.RESULT_OK) {
        viewModel.onVpnPermissionGranted()
      }
    }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
      val prepareIntent = viewModel.prepareVpnIntent()
      if (prepareIntent != null) {
        vpnConsentLauncher.launch(prepareIntent)
      } else {
        viewModel.startOrToggleConnection()
      }
    }

  val handleConnectClick: () -> Unit = {
    if (uiState.connectionState != ConnectionState.DISCONNECTED) {
      viewModel.startOrToggleConnection()
    } else {
      val needsNotificationPerm =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
          ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED

      if (needsNotificationPerm) {
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      } else {
        val prepareIntent = viewModel.prepareVpnIntent()
        if (prepareIntent != null) {
          vpnConsentLauncher.launch(prepareIntent)
        } else {
          viewModel.startOrToggleConnection()
        }
      }
    }
  }

  if (currentTab != WarpTab.HOME) {
    BackHandler { currentTab = WarpTab.HOME }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = ObsidianBg,
      contentWindowInsets = WindowInsets.safeDrawing,
      bottomBar = {
        if (!useNavRail) {
          NavigationBar(
            containerColor = ObsidianSurface,
            windowInsets = WindowInsets.navigationBars,
          ) {
            WarpTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { currentTab = tab },
                modifier = Modifier.testTag(tab.testTag),
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.labelFa,
                  )
                },
                label = { Text(tab.labelFa) },
                colors =
                  NavigationBarItemDefaults.colors(
                    selectedIconColor = ElectricCyan,
                    selectedTextColor = TextPrimary,
                    indicatorColor = ObsidianSurfaceElevated,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                  ),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useNavRail) {
          NavigationRail(containerColor = ObsidianSurface) {
            WarpTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = { currentTab = tab },
                modifier = Modifier.testTag(tab.testTag),
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.labelFa,
                  )
                },
                label = { Text(tab.labelFa) },
                colors =
                  NavigationRailItemDefaults.colors(
                    selectedIconColor = CloudflareAmberBright,
                    selectedTextColor = TextPrimary,
                    indicatorColor = ObsidianSurfaceElevated,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                  ),
              )
            }
          }
        }

        when (currentTab) {
          WarpTab.HOME ->
            HomeScreen(
              uiState = uiState,
              onConnectClick = handleConnectClick,
              onOpenServers = { currentTab = WarpTab.SERVERS },
              onRunSpeedTest = { viewModel.runSpeedTest() },
              onDismissError = { viewModel.clearError() },
              modifier = Modifier.weight(1f),
            )
          WarpTab.SERVERS ->
            ServersScreen(
              uiState = uiState,
              onSelectNode = { node ->
                viewModel.selectNode(node)
                currentTab = WarpTab.HOME
              },
              onScanNodes = { viewModel.scanNodes() },
              modifier = Modifier.weight(1f),
            )
          WarpTab.SETTINGS ->
            SettingsScreen(
              uiState = uiState,
              onSelectDnsMode = { viewModel.updateDnsMode(it) },
              onSelectMtu = { viewModel.updateMtu(it) },
              onToggleIpv6 = { viewModel.updateEnableIpv6(it) },
              onResetKeys = { viewModel.resetWarpKeys() },
              modifier = Modifier.weight(1f),
            )
        }
      }
    }
  }
}
