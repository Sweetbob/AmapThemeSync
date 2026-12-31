package com.sweetbob.amapthemesync
import android.app.AppOpsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper

class BootReceiver: BroadcastReceiver() {
 override fun onReceive(context: Context, intent: Intent) {
  val action = intent.action
  if (action != Intent.ACTION_BOOT_COMPLETED &&
      action != "android.intent.action.QUICKBOOT_POWERON" &&
      action != "com.htc.intent.action.QUICKBOOT_POWERON") return

  val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
  val amapEnabled = prefs.getBoolean("enabled", false)
  val pedestriansEnabled = prefs.getBoolean("pedestrians_enabled", false)
  if (!amapEnabled && !pedestriansEnabled) return

  val ops = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
  val allowed = ops.checkOpNoThrow(
   AppOpsManager.OPSTR_GET_USAGE_STATS,
   android.os.Process.myUid(),
   context.packageName
  ) == AppOpsManager.MODE_ALLOWED
  if (amapEnabled && !allowed) return

  Handler(Looper.getMainLooper()).postDelayed({
   val current = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
   if (current.getBoolean("pedestrians_enabled", false)) {
    try {
     val command = Intent("com.leapmotor.speech.tocarcontrol").apply {
      putExtra("type", "PEDESTRIANS_ALERT")
      putExtra("state", "0")
     }
     context.sendBroadcast(command)
    } catch (_: Exception) {
     // Vehicle firmware may reject the broadcast.
    }
   }

   if (current.getBoolean("enabled", false)) {
    try {
     val serviceIntent = Intent(context, SyncService::class.java)
     if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(serviceIntent)
     else context.startService(serviceIntent)
    } catch (_: Exception) {
     // Device firmware may restrict background startup.
    }
   }
  }, 15000L)
 }
}
