package com.sweetbob.amapthemesync

import android.app.Activity
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var themeValue: TextView
    private lateinit var statusTitle: TextView
    private lateinit var statusSubtitle: TextView
    private lateinit var permissionValue: TextView
    private lateinit var autoSwitch: Switch
    private lateinit var pedestrianSwitch: Switch
    private lateinit var root: LinearLayout
    private val prefs by lazy { getSharedPreferences("settings", Context.MODE_PRIVATE) }
    private val night: Boolean get() = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    private fun color(light: Int, dark: Int) = if (night) dark else light
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

    private fun rounded(fill: Int, radius: Int = 22): GradientDrawable =
        GradientDrawable().apply { setColor(fill); cornerRadius = dp(radius).toFloat() }

    private fun label(text: String, size: Float, tint: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(tint)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            includeFontPadding = true
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        refreshStatus()
        if (prefs.getBoolean("enabled", false) && hasUsageAccess()) startSync()
    }

    override fun onResume() {
        super.onResume()
        if (::root.isInitialized) refreshStatus()
    }

    private fun buildUi() {
        val page = color(Color.rgb(246, 248, 252), Color.rgb(17, 22, 33))
        val card = color(Color.WHITE, Color.rgb(31, 39, 54))
        val primary = color(Color.rgb(25, 35, 52), Color.rgb(242, 245, 252))
        val secondary = color(Color.rgb(91, 103, 122), Color.rgb(177, 188, 207))
        window.statusBarColor = page
        window.navigationBarColor = page
        window.decorView.systemUiVisibility = if (night) 0 else View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val scroll = ScrollView(this).apply { isFillViewport = true; setBackgroundColor(page) }
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(28), dp(22), dp(28), dp(24))
            setBackgroundColor(page)
        }
        scroll.addView(root)
        setContentView(scroll)

        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val logo = TextView(this).apply {
            text = "➤"
            textSize = 30f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = rounded(Color.rgb(31, 119, 232), 18)
            layoutParams = LinearLayout.LayoutParams(dp(58), dp(58))
        }
        header.addView(logo)
        val heading = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), 0, 0, 0) }
        heading.addView(label("小林工具箱", 25f, primary, true))
        heading.addView(label("零跑车机实用工具集", 13f, secondary))
        header.addView(heading, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(header)

        val statusCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(18), dp(22), dp(18))
            background = rounded(color(Color.rgb(231, 240, 255), Color.rgb(35, 62, 105)), 22)
        }
        val statusRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val statusMark = label("✓", 25f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            background = rounded(Color.rgb(93, 151, 245), 40)
            layoutParams = LinearLayout.LayoutParams(dp(46), dp(46))
        }
        statusRow.addView(statusMark)
        val statusText = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(15), 0, 0, 0) }
        statusTitle = label("主题状态", 19f, color(Color.rgb(28, 57, 101), Color.WHITE), true)
        statusSubtitle = label("", 14f, color(Color.rgb(55, 83, 126), Color.rgb(208, 221, 244)))
        statusText.addView(statusTitle)
        statusText.addView(statusSubtitle)
        statusRow.addView(statusText)
        statusCard.addView(statusRow)
        themeValue = label("", 15f, color(Color.rgb(44, 67, 99), Color.rgb(215, 227, 247))).apply { setPadding(0, dp(14), 0, 0) }
        statusCard.addView(themeValue)
        root.addView(statusCard, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(28) })

        val settingsCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
            background = rounded(card, 20)
        }
        val autoRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(12), 0, dp(12))
        }
        val autoText = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        autoText.addView(label("开机自动同步", 17f, primary, true))
        autoText.addView(label("设备启动后自动运行并同步高德主题", 13f, secondary))
        autoRow.addView(autoText, LinearLayout.LayoutParams(0, -2, 1f))
        autoSwitch = Switch(this).apply {
            text = ""
            isChecked = prefs.getBoolean("enabled", false)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("enabled", checked).apply()
                if (checked) {
                    if (hasUsageAccess()) startSync() else {
                        Toast.makeText(this@MainActivity, "请先授予使用情况访问权限", Toast.LENGTH_LONG).show()
                        openUsageSettings()
                    }
                } else stopService(Intent(this@MainActivity, SyncService::class.java))
                refreshStatus()
            }
        }
        autoRow.addView(autoSwitch)
        settingsCard.addView(autoRow)
        settingsCard.addView(View(this).apply { setBackgroundColor(color(Color.rgb(231, 235, 242), Color.rgb(57, 68, 88))) },
            LinearLayout.LayoutParams(-1, dp(1)))

        val permissionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(15), 0, dp(15))
            isClickable = true
            isFocusable = true
            setOnClickListener { openUsageSettings() }
        }
        val permissionText = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        permissionText.addView(label("使用情况访问权限", 17f, primary, true))
        permissionText.addView(label("用于检测高德地图是否正在运行", 13f, secondary))
        permissionRow.addView(permissionText, LinearLayout.LayoutParams(0, -2, 1f))
        permissionValue = label("", 13f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(7), dp(12), dp(7))
            background = rounded(Color.rgb(75, 130, 210), 24)
        }
        permissionRow.addView(permissionValue)
        permissionRow.addView(label("›", 30f, secondary).apply { setPadding(dp(12), 0, 0, 0); gravity = Gravity.CENTER })
        settingsCard.addView(permissionRow)
        root.addView(settingsCard, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(22) })

        val startButton = TextView(this).apply {
            text = "▶    检查权限并启动"
            textSize = 17f
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.rgb(14, 42, 79))
            background = rounded(Color.rgb(137, 184, 255), 32)
            setPadding(dp(16), dp(17), dp(16), dp(17))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                if (hasUsageAccess()) {
                    if (prefs.getBoolean("enabled", false)) startSync()
                    Toast.makeText(this@MainActivity, "权限已授予", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@MainActivity, "尚未授予使用情况访问权限", Toast.LENGTH_LONG).show()
                    openUsageSettings()
                }
                refreshStatus()
            }
        }

        root.addView(startButton, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(22) })

        // Separator between independent toolkit modules.
        root.addView(View(this).apply {
            setBackgroundColor(color(Color.rgb(205, 213, 225), Color.rgb(65, 76, 95)))
        }, LinearLayout.LayoutParams(-1, dp(1)).apply { topMargin = dp(28); bottomMargin = dp(24) })

        val pedestrianCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(18))
            background = rounded(card, 20)
        }
        pedestrianCard.addView(label("行人提示音", 20f, primary, true))
        pedestrianCard.addView(label("车辆启动后按设置执行提示音控制", 13f, secondary).apply {
            setPadding(0, dp(5), 0, dp(14))
        })
        val pedestrianRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val pedestrianText = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        pedestrianText.addView(label("开机后自动关闭", 16f, primary, true))
        pedestrianText.addView(label("开机等待 15 秒后发送控制指令", 12f, secondary))
        pedestrianRow.addView(pedestrianText, LinearLayout.LayoutParams(0, -2, 1f))
        pedestrianSwitch = Switch(this).apply {
            text = ""
            isChecked = prefs.getBoolean("pedestrians_enabled", false)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("pedestrians_enabled", checked).apply()
                Toast.makeText(this@MainActivity,
                    if (checked) "已启用：下次开机等待 15 秒执行" else "已关闭：不再发送控制指令",
                    Toast.LENGTH_LONG).show()
            }
        }
        pedestrianRow.addView(pedestrianSwitch)
        pedestrianCard.addView(pedestrianRow)
        root.addView(pedestrianCard)

    }

    private fun hasUsageAccess(): Boolean {
        val ops = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        return ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), packageName) == AppOpsManager.MODE_ALLOWED
    }

    private fun openUsageSettings() { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
    private fun startSync() { startService(Intent(this, SyncService::class.java)) }

    private fun refreshStatus() {
        val isNight = night
        val granted = hasUsageAccess()
        val enabled = prefs.getBoolean("enabled", false)
        themeValue.text = "当前系统主题：${if (isNight) "深色模式" else "浅色模式"}"
        statusTitle.text = if (granted && enabled) "同步已就绪" else "等待设置"
        statusSubtitle.text = if (granted && enabled) "自动同步已开启" else "完成权限设置后即可自动同步"
        permissionValue.text = if (granted) "已授权" else "未授权"
        permissionValue.background = rounded(if (granted) Color.rgb(45, 145, 105) else Color.rgb(173, 76, 82), 24)
        if (::autoSwitch.isInitialized && autoSwitch.isChecked != enabled) autoSwitch.isChecked = enabled
    }
}
