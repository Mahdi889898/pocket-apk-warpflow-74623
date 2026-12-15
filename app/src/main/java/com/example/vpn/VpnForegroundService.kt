package com.example.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

class VpnForegroundService : Service() {

  override fun onCreate() {
    super.onCreate()
    ensureChannel()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_DISCONNECT -> {
        WarpVpnManager.getInstance(applicationContext).disconnect()
        stopSelf()
        return START_NOT_STICKY
      }
      ACTION_STOP -> {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        return START_NOT_STICKY
      }
      else -> {
        val title = intent?.getStringExtra(EXTRA_TITLE) ?: getString(R.string.status_connected)
        val subtitle =
          intent?.getStringExtra(EXTRA_SUBTITLE) ?: "تونل کلادفلر فعال است"
        val notification = buildNotification(title, subtitle)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
          startForeground(
            NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
          )
        } else {
          startForeground(NOTIFICATION_ID, notification)
        }
      }
    }
    return START_STICKY
  }

  override fun onBind(intent: Intent?): IBinder? = null

  private fun ensureChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = getSystemService(NotificationManager::class.java)
      val existing = manager.getNotificationChannel(CHANNEL_ID)
      if (existing == null) {
        val channel =
          NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_LOW,
          ).apply {
            description = getString(R.string.notif_channel_desc)
            setShowBadge(false)
          }
        manager.createNotificationChannel(channel)
      }
    }
  }

  private fun buildNotification(title: String, subtitle: String): Notification {
    val openIntent =
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val openPendingIntent =
      PendingIntent.getActivity(
        this,
        0,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val disconnectIntent =
      Intent(this, VpnForegroundService::class.java).apply { action = ACTION_DISCONNECT }
    val disconnectPendingIntent =
      PendingIntent.getService(
        this,
        1,
        disconnectIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_stat_shield)
      .setContentTitle(title)
      .setContentText(subtitle)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setCategory(NotificationCompat.CATEGORY_SERVICE)
      .setContentIntent(openPendingIntent)
      .addAction(0, getString(R.string.notif_disconnect), disconnectPendingIntent)
      .build()
  }

  companion object {
    private const val CHANNEL_ID = "warpflow_vpn_status"
    private const val NOTIFICATION_ID = 2408
    private const val ACTION_START_OR_UPDATE = "com.example.vpn.ACTION_UPDATE"
    private const val ACTION_DISCONNECT = "com.example.vpn.ACTION_DISCONNECT"
    private const val ACTION_STOP = "com.example.vpn.ACTION_STOP"
    private const val EXTRA_TITLE = "extra_title"
    private const val EXTRA_SUBTITLE = "extra_subtitle"

    fun startOrUpdate(context: Context, title: String, subtitle: String) {
      val intent =
        Intent(context, VpnForegroundService::class.java).apply {
          action = ACTION_START_OR_UPDATE
          putExtra(EXTRA_TITLE, title)
          putExtra(EXTRA_SUBTITLE, subtitle)
        }
      ContextCompat.startForegroundService(context, intent)
    }

    fun stop(context: Context) {
      val intent =
        Intent(context, VpnForegroundService::class.java).apply { action = ACTION_STOP }
      context.stopService(intent)
    }
  }
}
