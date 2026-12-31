package com.sweetbob.amapthemesync

import android.app.AppOpsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

        fun record(message: String) {
            val time = SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            prefs.edit().putString("boot_diag", "$time  $message").apply()
        }

        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != "android.intent.action.QUICKBOOT_POWERON" &&
            action != "com.htc.intent.action.QUICKBOOT_POWERON"
        ) {
            record("收到非目标广播：$action")
            return
        }

        record("已收到开机广播")
        val amapEnabled = prefs.getBoolean("enabled", false)
        val pedestriansEnabled = prefs.getBoolean("pedestrians_enabled", false)
        if (!amapEnabled && !pedestriansEnabled) {
            record("开机广播已收到，但两个模块均未启用")
            return
        }

        val ops = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val allowed = ops.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName
        ) == AppOpsManager.MODE_ALLOWED

        if (amapEnabled && !allowed && !pedestriansEnabled) {
            record("高德模块因未授予使用情况访问权限而跳过")
            return
        }

        record(if (amapEnabled && !allowed)
            "已收到开机广播；高德权限未授权，行人模块已启用"
        else
            "开机后 15 秒延迟任务已安排"
        )

        Handler(Looper.getMainLooper()).postDelayed({
            val current = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
            record("15 秒延迟回调已执行")

            if (current.getBoolean("pedestrians_enabled", false)) {
                try {
                    val command = Intent("com.leapmotor.speech.tocarcontrol").apply {
                        putExtra("type", "PEDESTRIANS_ALERT")
                        putExtra("state", "0")
                    }
                    record("行人提示音广播调用已发起；不代表车辆已执行")
                    context.sendBroadcast(command)
                } catch (e: Exception) {
                    record("广播调用异常：${e.javaClass.simpleName}: ${e.message ?: "无详细信息"}")
                }
            } else {
                record("延迟回调时行人模块未启用，未发起广播")
            }

            if (current.getBoolean("enabled", false) && allowed) {
                try {
                    val serviceIntent = Intent(context, SyncService::class.java)
                    if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(serviceIntent)
                    else context.startService(serviceIntent)
                } catch (e: Exception) {
                    record("高德同步服务启动异常：${e.javaClass.simpleName}")
                }
            }
        }, 15000L)
    }
}
