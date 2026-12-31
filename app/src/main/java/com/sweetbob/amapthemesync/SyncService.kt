package com.sweetbob.amapthemesync
import android.app.*
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.*
import androidx.core.app.NotificationCompat
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
class SyncService:Service(){
 private val executor=Executors.newSingleThreadScheduledExecutor()
 @Volatile private var currentForeground:String?=null
 @Volatile private var lastMode=-1
 private var lastEventQueryTime=0L
 private var lastSentAt=0L
 override fun onCreate(){super.onCreate();createChannel();startForeground(11,notification("等待高德地图进入前台"));executor.scheduleWithFixedDelay({checkAmap()},0,1500,TimeUnit.MILLISECONDS)}
 private fun checkAmap(){
  try{
   val now=System.currentTimeMillis()
   val manager=getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
   // Bootstrap from a wider history once, then consume only new events with a small overlap.
   // The previous 10-second rolling window forgot the foreground app after 10 seconds of inactivity.
   val from=if(lastEventQueryTime==0L) now-24*60*60*1000L else (lastEventQueryTime-1500L).coerceAtLeast(0L)
   val events=manager.queryEvents(from,now)
   val event=UsageEvents.Event()
   var latestProcessed=lastEventQueryTime
   while(events.hasNextEvent()){
    events.getNextEvent(event)
    if(event.timeStamp<lastEventQueryTime) continue
    when(event.eventType){
     UsageEvents.Event.MOVE_TO_FOREGROUND -> currentForeground=event.packageName
     UsageEvents.Event.MOVE_TO_BACKGROUND -> if(event.packageName==currentForeground) currentForeground=null
    }
    if(event.timeStamp>latestProcessed) latestProcessed=event.timeStamp
   }
   lastEventQueryTime=now
   val isAmap=currentForeground==AMAP_PACKAGE
   val night=(resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES
   // AmapAuto protocol: 0=automatic, 1=day, 2=night.
   val mode=if(night)2 else 1
   if(isAmap&&(mode!=lastMode||SystemClock.elapsedRealtime()-lastSentAt>60000)){
    Thread.sleep(1200)
    val intent=Intent(ACTION_AMAP_THEME).apply{
     putExtra("KEY_TYPE",10048)
     putExtra("EXTRA_DAY_NIGHT_MODE",mode)
     addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES)
    }
    sendBroadcast(intent);lastMode=mode;lastSentAt=SystemClock.elapsedRealtime()
    updateNotification("已向高德发送"+if(night)"深色模式" else "浅色模式")
   }else{updateNotification(if(isAmap)"高德正在前台" else "等待高德地图进入前台")}
  }catch(_:Exception){updateNotification("同步运行中，请检查使用情况访问权限")}
 }
 private fun createChannel(){if(Build.VERSION.SDK_INT>=26)getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("amap_sync","高德主题同步",NotificationManager.IMPORTANCE_LOW))}
 private fun notification(message:String):Notification=NotificationCompat.Builder(this,"amap_sync").setSmallIcon(android.R.drawable.ic_menu_day).setContentTitle("高德日夜模式同步").setContentText(message).setOngoing(true).build()
 private fun updateNotification(message:String){getSystemService(NotificationManager::class.java).notify(11,notification(message))}
 override fun onDestroy(){executor.shutdownNow();super.onDestroy()}
 override fun onBind(intent:Intent?):IBinder?=null
 companion object{private const val AMAP_PACKAGE="com.autonavi.amapauto";private const val ACTION_AMAP_THEME="AUTONAVI_STANDARD_BROADCAST_RECV"}
}
