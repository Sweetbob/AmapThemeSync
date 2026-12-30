package com.sweetbob.amapthemesync
import android.app.Activity
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.*
class MainActivity:Activity(){
 private lateinit var themeView:TextView
 private lateinit var permissionView:TextView
 private val prefs by lazy{getSharedPreferences("settings",Context.MODE_PRIVATE)}
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(32,32,32,24)}
  root.addView(TextView(this).apply{text="高德日夜模式同步";textSize=25f})
  themeView=TextView(this).apply{textSize=18f;setPadding(0,28,0,12)};root.addView(themeView)
  permissionView=TextView(this).apply{textSize=16f;setPadding(0,8,0,24)};root.addView(permissionView)
  root.addView(Switch(this).apply{
   text="开机自动同步";textSize=18f;isChecked=prefs.getBoolean("enabled",false)
   setOnCheckedChangeListener{_,checked->
    prefs.edit().putBoolean("enabled",checked).apply()
    if(checked){if(hasUsageAccess())startSync() else {Toast.makeText(this@MainActivity,"请授予使用情况访问权限",Toast.LENGTH_LONG).show();startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))}}
    else stopService(Intent(this@MainActivity,SyncService::class.java))
    refreshStatus()
   }
  })
  root.addView(Button(this).apply{text="打开使用情况访问权限设置";setOnClickListener{startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))}})
  root.addView(Button(this).apply{text="检查权限并启动";setOnClickListener{if(hasUsageAccess()){if(prefs.getBoolean("enabled",false))startSync();Toast.makeText(this@MainActivity,"权限已授予",Toast.LENGTH_SHORT).show()}else{Toast.makeText(this@MainActivity,"尚未授予权限",Toast.LENGTH_LONG).show();startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))};refreshStatus()}})
  setContentView(root);refreshStatus()
  if(prefs.getBoolean("enabled",false)&&hasUsageAccess())startSync()
 }
 override fun onResume(){super.onResume();refreshStatus()}
 private fun hasUsageAccess():Boolean{val ops=getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager;return ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,android.os.Process.myUid(),packageName)==AppOpsManager.MODE_ALLOWED}
 private fun startSync(){startService(Intent(this,SyncService::class.java))}
 private fun refreshStatus(){val night=(resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES;themeView.text="当前系统主题："+if(night)"深色模式" else "浅色模式";permissionView.text="使用情况访问权限："+if(hasUsageAccess())"已授予" else "未授予"}
}
