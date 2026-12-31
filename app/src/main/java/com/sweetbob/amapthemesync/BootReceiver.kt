package com.sweetbob.amapthemesync
import android.app.AppOpsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
class BootReceiver:BroadcastReceiver(){
 override fun onReceive(context:Context,intent:Intent){
  val action=intent.action
  if(action!=Intent.ACTION_BOOT_COMPLETED&&action!="android.intent.action.QUICKBOOT_POWERON"&&action!="com.htc.intent.action.QUICKBOOT_POWERON")return
  val prefs=context.getSharedPreferences("settings",Context.MODE_PRIVATE)
  val amapEnabled=prefs.getBoolean("enabled",false)\n  val pedestriansEnabled=prefs.getBoolean("pedestrians_enabled",false)\n  if(!amapEnabled&&!pedestriansEnabled)return
  val ops=context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
  val allowed=ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,android.os.Process.myUid(),context.packageName)==AppOpsManager.MODE_ALLOWED
  if(amapEnabled&&!allowed)return
  // Some head units deliver BOOT_COMPLETED before their launcher/navigation stack is ready.
  // Delay startup slightly so UsageStats has time to record the foreground app.
  Handler(Looper.getMainLooper()).postDelayed({
   try{
    val serviceIntent=Intent(context,SyncService::class.java)
    if(Build.VERSION.SDK_INT>=26)context.startForegroundService(serviceIntent) else context.startService(serviceIntent)
   }catch(_:Exception){/* Device firmware may restrict background startup; next app launch can start it. */}
  },8000L)
 }
}
