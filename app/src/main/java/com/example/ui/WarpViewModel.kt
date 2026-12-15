package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import com.example.data.CloudflareEndpointNode
import com.example.data.DnsMode
import com.example.data.VpnUiState
import com.example.vpn.WarpVpnManager
import kotlinx.coroutines.flow.StateFlow

class WarpViewModel(application: Application) : AndroidViewModel(application) {

  private val manager = WarpVpnManager.getInstance(application)

  val uiState: StateFlow<VpnUiState> = manager.uiState

  fun prepareVpnIntent(): Intent? = manager.prepareVpnIntent()

  fun startOrToggleConnection() {
    manager.toggleConnection()
  }

  fun onVpnPermissionGranted() {
    manager.connect()
  }

  fun scanNodes() {
    manager.scanNodes()
  }

  fun selectNode(node: CloudflareEndpointNode) {
    manager.selectNode(node)
  }

  fun updateDnsMode(mode: DnsMode) {
    manager.updateDnsMode(mode)
  }

  fun updateMtu(mtu: Int) {
    manager.updateMtu(mtu)
  }

  fun updateEnableIpv6(enabled: Boolean) {
    manager.updateEnableIpv6(enabled)
  }

  fun resetWarpKeys() {
    manager.resetWarpKeys()
  }

  fun runSpeedTest() {
    manager.runSpeedTest()
  }

  fun clearError() {
    manager.clearError()
  }
}
