package com.sweetbob.amapthemesync
import android.app.AppOpsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
class BootReceiver:BroadcastReceiver(){
 override fun onReceive(context:Context,intent:Intent){
  if(intent.action==Intent.ACTION_BOOT_COMPLETED&&context.getSharedPreferences("settings",Context.MODE_PRIVATE).getBoolean("enabled",false)){
   val ops=context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
   val allowed=ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,android.os.Process.myUid(),context.packageName)==AppOpsManager.MODE_ALLOWED
   if(allowed)context.startService(Intent(context,SyncService::class.java))
  }
 }
}
