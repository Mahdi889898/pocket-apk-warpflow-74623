package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.warpDataStore: DataStore<Preferences> by preferencesDataStore(name = "warpflow_prefs")

class WarpPreferencesRepository(private val context: Context) {

  private object Keys {
    val PRIVATE_KEY = stringPreferencesKey("warp_private_key")
    val PUBLIC_KEY = stringPreferencesKey("warp_public_key")
    val DEVICE_ID = stringPreferencesKey("warp_device_id")
    val TOKEN = stringPreferencesKey("warp_token")
    val IPV4_ADDRESS = stringPreferencesKey("warp_ipv4")
    val IPV6_ADDRESS = stringPreferencesKey("warp_ipv6")
    val PEER_PUBLIC_KEY = stringPreferencesKey("warp_peer_public_key")
    val DEFAULT_ENDPOINT = stringPreferencesKey("warp_default_endpoint")
    val CLIENT_ID = stringPreferencesKey("warp_client_id")

    val DNS_MODE = stringPreferencesKey("settings_dns_mode")
    val MTU = intPreferencesKey("settings_mtu")
    val AUTO_PICK_FASTEST = booleanPreferencesKey("settings_auto_fastest")
    val SELECTED_NODE_ID = stringPreferencesKey("settings_selected_node")
    val ENABLE_IPV6 = booleanPreferencesKey("settings_enable_ipv6")
  }

  val settingsFlow: Flow<AppSettings> =
    context.warpDataStore.data.map { prefs ->
      AppSettings(
        dnsMode = DnsMode.fromId(prefs[Keys.DNS_MODE] ?: DnsMode.STANDARD.id),
        mtu = prefs[Keys.MTU] ?: 1280,
        autoPickFastest = prefs[Keys.AUTO_PICK_FASTEST] ?: true,
        selectedNodeId = prefs[Keys.SELECTED_NODE_ID] ?: "auto",
        enableIpv6 = prefs[Keys.ENABLE_IPV6] ?: false,
      )
    }

  val accountFlow: Flow<WarpAccount?> =
    context.warpDataStore.data.map { prefs -> readAccount(prefs) }

  suspend fun getAccount(): WarpAccount? {
    val prefs = context.warpDataStore.data.first()
    return readAccount(prefs)
  }

  suspend fun getSettings(): AppSettings = settingsFlow.first()

  suspend fun saveAccount(account: WarpAccount) {
    context.warpDataStore.edit { prefs ->
      prefs[Keys.PRIVATE_KEY] = account.privateKey
      prefs[Keys.PUBLIC_KEY] = account.publicKey
      prefs[Keys.DEVICE_ID] = account.deviceId
      prefs[Keys.TOKEN] = account.token
      prefs[Keys.IPV4_ADDRESS] = account.ipv4Address
      prefs[Keys.IPV6_ADDRESS] = account.ipv6Address
      prefs[Keys.PEER_PUBLIC_KEY] = account.peerPublicKey
      prefs[Keys.DEFAULT_ENDPOINT] = account.defaultEndpoint
      prefs[Keys.CLIENT_ID] = account.clientId
    }
  }

  suspend fun clearAccount() {
    context.warpDataStore.edit { prefs ->
      prefs.remove(Keys.PRIVATE_KEY)
      prefs.remove(Keys.PUBLIC_KEY)
      prefs.remove(Keys.DEVICE_ID)
      prefs.remove(Keys.TOKEN)
      prefs.remove(Keys.IPV4_ADDRESS)
      prefs.remove(Keys.IPV6_ADDRESS)
      prefs.remove(Keys.PEER_PUBLIC_KEY)
      prefs.remove(Keys.DEFAULT_ENDPOINT)
      prefs.remove(Keys.CLIENT_ID)
    }
  }

  suspend fun updateDnsMode(mode: DnsMode) {
    context.warpDataStore.edit { it[Keys.DNS_MODE] = mode.id }
  }

  suspend fun updateMtu(mtu: Int) {
    context.warpDataStore.edit { it[Keys.MTU] = mtu.coerceIn(1200, 1420) }
  }

  suspend fun updateSelectedNode(nodeId: String, autoFastest: Boolean) {
    context.warpDataStore.edit {
      it[Keys.SELECTED_NODE_ID] = nodeId
      it[Keys.AUTO_PICK_FASTEST] = autoFastest
    }
  }

  suspend fun updateEnableIpv6(enabled: Boolean) {
    context.warpDataStore.edit { it[Keys.ENABLE_IPV6] = enabled }
  }

  private fun readAccount(prefs: Preferences): WarpAccount? {
    val priv = prefs[Keys.PRIVATE_KEY] ?: return null
    val pub = prefs[Keys.PUBLIC_KEY] ?: return null
    val id = prefs[Keys.DEVICE_ID] ?: return null
    val token = prefs[Keys.TOKEN] ?: return null
    val v4 = prefs[Keys.IPV4_ADDRESS] ?: return null
    val peerPub = prefs[Keys.PEER_PUBLIC_KEY] ?: return null
    return WarpAccount(
      privateKey = priv,
      publicKey = pub,
      deviceId = id,
      token = token,
      ipv4Address = v4,
      ipv6Address = prefs[Keys.IPV6_ADDRESS].orEmpty(),
      peerPublicKey = peerPub,
      defaultEndpoint = prefs[Keys.DEFAULT_ENDPOINT] ?: "engage.cloudflareclient.com:2408",
      clientId = prefs[Keys.CLIENT_ID].orEmpty(),
    )
  }
}
