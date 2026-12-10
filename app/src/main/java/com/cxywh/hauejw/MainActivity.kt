package com.cxywh.hauejw

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.core.view.WindowCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Diag.attach(getExternalFilesDir(null) ?: filesDir)   // 吞掉的失败落到 diag.log，adb 可直取
        val prefs = Prefs(this)
        C.setTheme(prefs.theme, parseAccent(prefs.accent))
        // 教务地址：上次探到能用的先试，探到新的再存回去（学校换域名后老地址 124.system 已关停）
        JwApi.savedBase = prefs.jwHost
        JwApi.onBaseResolved = { b -> prefs.jwHost = b }

        // 系统清过后台时闹钟可能被清掉：启动时补排一次，漏掉的补查一次；后台线程，不拖慢启动
        Thread {
            runCatching {
                CardWatch.ensureWatchdog(this)
                CardWatch.catchUp(this)
            }.onFailure { Diag.record("CardWatch.start", it) }
        }.start()

        setContent {
            val p = C.palette
            // 状态栏图标跟着主题走：浅色主题用深色图标，暗色/玻璃主题用浅色图标
            LaunchedEffect(p.dark) {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !p.dark
                    isAppearanceLightNavigationBars = !p.dark
                }
            }
            Box(Modifier.fillMaxSize().background(p.bg)) {
                // 不再铺满整屏：顶部避开状态栏（任务栏），底部避开导航栏
                Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                    // 方块皮肤：默认文字样式只换字体族，字号/字距还是各处自己写的，布局不会重排。
                    // 但 Zpix 的 ascent+descent 几乎等于 1em，Compose 默认又关掉字体内边距，
                    // 相邻两行会贴在一起（成绩卡里「共 10 门…」压住「加权平均分」），
                    // 所以这里把 includeFontPadding 打开，让每行按字体自身的高度留边。
                    // 纸墨与经典不进这一层，一个像素都不变。
                    if (p.pixel) {
                        CompositionLocalProvider(
                            LocalTextStyle provides remember {
                                TextStyle(
                                    fontFamily = T.zpix,
                                    platformStyle = PlatformTextStyle(includeFontPadding = true),
                                )
                            },
                        ) { Root(prefs) }
                    } else {
                        Root(prefs)
                    }
                }
            }
        }
    }
}
