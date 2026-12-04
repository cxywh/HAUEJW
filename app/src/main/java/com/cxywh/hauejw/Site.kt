package com.cxywh.hauejw

import android.content.Context
import android.content.Intent
import android.net.Uri
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * 自建站点：公告、更新记录、意见反馈。
 *
 * 三条线都走 https://hauejw.cxywh.cn （子域托管在 Cloudflare，回源到 VPS）：
 *  - notices.json  公告（只在 App 里看，不申请通知权限）
 *  - updates.json  版本与更新记录（不调 GitHub API，大陆访问不稳、还有限流）
 *  - api/feedback  反馈入库
 *
 * 这些请求跟教务系统完全独立：站点挂了不影响课表，教务挂了也不影响公告。
 */
internal object Site {

    const val BASE = "https://hauejw.cxywh.cn"

    private const val UA = "HAUEJW-Android"

    fun get(path: String): String {
        val conn = URL(if (path.startsWith("http")) path else BASE + path)
            .openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 12000
        conn.requestMethod = "GET"
        conn.setRequestProperty("User-Agent", UA)
        conn.setRequestProperty("Accept", "application/json")
        try {
            val code = conn.responseCode
            if (code !in 200..299) error("HTTP $code")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    /** 公告。站点不可达时抛异常，调用方要兜住 */
    fun notices(): List<Notice> {
        val arr = JSONObject(get("/notices.json")).optJSONArray("items") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id")
            val title = o.optString("title")
            if (id.isBlank() || title.isBlank()) return@mapNotNull null
            Notice(
                id = id,
                date = o.optString("date"),
                title = title,
                body = o.optString("body"),
                action = o.optString("action"),
                actionText = o.optString("actionText"),
                level = o.optString("level", "info"),
                until = o.optString("until"),
            )
        }
    }

    /** 更新记录。最新那条排最前 */
    fun updates(): UpdateInfo {
        val o = JSONObject(get("/updates.json"))
        val arr = o.optJSONArray("items") ?: return UpdateInfo("", 0, 0, emptyList())
        val items = (0 until arr.length()).mapNotNull { i ->
            val r = arr.optJSONObject(i) ?: return@mapNotNull null
            val notes = r.optJSONArray("notes")
            Release(
                version = r.optString("version"),
                code = r.optInt("code"),
                date = r.optString("date"),
                title = r.optString("title"),
                url = r.optString("url"),
                notes = if (notes == null) emptyList()
                else (0 until notes.length()).map { notes.optString(it) }.filter { it.isNotBlank() },
            )
        }
        return UpdateInfo(
            latest = o.optString("latest"),
            latestCode = o.optInt("latestCode"),
            minSupportedCode = o.optInt("minSupportedCode"),
            items = items,
        )
    }

    /** 反馈。成功返回 null，失败返回一句给人看的错误 */
    fun sendFeedback(
        type: String,
        body: String,
        contact: String,
        versionName: String,
        versionCode: Int,
        device: String,
    ): String? {
        val payload = JSONObject()
            .put("type", type)
            .put("body", body)
            .put("contact", contact)
            .put("versionName", versionName)
            .put("versionCode", versionCode)
            .put("device", device)
            .put("website", "")
        val conn = URL("$BASE/api/feedback").openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 15000
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.setRequestProperty("User-Agent", UA)
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        return try {
            conn.outputStream.use { it.write(payload.toString().toByteArray()) }
            val code = conn.responseCode
            when {
                code == 429 -> "提交太频繁了，过会儿再试"
                code !in 200..299 -> "服务器返回 $code，稍后再试"
                else -> {
                    val ok = runCatching {
                        JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).optBoolean("ok")
                    }.getOrDefault(false)
                    if (ok) null else "服务器没接受这条反馈"
                }
            }
        } catch (e: Exception) {
            "网络不通，先复制下来吧"
        } finally {
            conn.disconnect()
        }
    }

    fun versionName(ctx: Context): String =
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: ""

    fun versionCode(ctx: Context): Int = runCatching {
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        if (android.os.Build.VERSION.SDK_INT >= 28) info.longVersionCode.toInt() else @Suppress("DEPRECATION") info.versionCode
    }.getOrDefault(0)

    fun open(ctx: Context, url: String) {
        if (url.isBlank()) return
        runCatching {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

internal data class Notice(
    val id: String,
    val date: String,
    val title: String,
    val body: String,
    val action: String,
    val actionText: String,
    val level: String,
    val until: String,
) {
    /** until 形如 2026-12-31，空串表示长期有效 */
    fun expired(today: String = java.time.LocalDate.now().toString()): Boolean =
        until.isNotBlank() && until.length >= 10 && until < today
}

internal data class Release(
    val version: String,
    val code: Int,
    val date: String,
    val title: String,
    val url: String,
    val notes: List<String>,
)

internal data class UpdateInfo(
    val latest: String,
    val latestCode: Int,
    val minSupportedCode: Int,
    val items: List<Release>,
)
