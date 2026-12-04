package com.cxywh.hauejw

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 公告的三种出现方式：
 *  1. NoticeCard —— 打开应用时贴在课表页顶上，可关闭、可去「关于」里永久屏蔽
 *  2. AboutPane 里的公告列表 —— 想看历史就翻这里
 *  3. UpdatesPane 里的更新记录 —— 版本号与每次改了什么
 *
 * 全程不申请通知权限：公告只在 App 前台可见。
 */
@Composable
internal fun NoticeCard(
    notice: Notice,
    onClose: () -> Unit,
    onOpen: (Notice) -> Unit,
) {
    val paper = C.palette.paper
    val shape = RoundedCornerShape(S.corner)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = if (paper) 16.dp else 14.dp, vertical = 6.dp)
            .clip(shape).background(if (paper) C.selBg else C.card)
            .then(if (paper) Modifier.border(1.5.dp, C.ink, shape) else Modifier)
            .clickable { if (notice.action.isNotBlank()) onOpen(notice) }
            .padding(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        SlashMark(4.dp, 13.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                notice.title,
                style = if (paper) T.head(13.sp) else androidx.compose.ui.text.TextStyle(
                    fontSize = 13.sp, fontWeight = FontWeight.Bold, color = C.fg,
                ),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (notice.body.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    notice.body,
                    style = if (paper) T.body(11.5.sp, C.fgSub) else androidx.compose.ui.text.TextStyle(
                        fontSize = 11.5.sp, color = C.fgSub,
                    ),
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            if (notice.action.isNotBlank() && notice.actionText.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    notice.actionText,
                    style = if (paper) T.num(11.sp, C.accent) else androidx.compose.ui.text.TextStyle(
                        fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = C.accent,
                    ),
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Box(
            Modifier.size(24.dp).clip(RoundedCornerShape(S.corner)).clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Close, contentDescription = "关闭公告", tint = C.dim, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Spacer(Modifier.height(4.dp))
    InkGroupLabel(text)
    Spacer(Modifier.height(8.dp))
}

/** 「关于」：版本、更新记录、公告、反馈入口都在这里 */
@Composable
internal fun AboutPane(
    prefs: Prefs,
    onFeedback: () -> Unit,
    onClose: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val paper = C.palette.paper

    var checking by remember { mutableStateOf(false) }
    var update by remember { mutableStateOf<UpdateInfo?>(null) }
    var checkMsg by remember { mutableStateOf("") }
    val notices = remember { mutableStateOf<List<Notice>>(emptyList()) }
    var noticesHint by remember { mutableStateOf("") }
    // SharedPreferences 的读写不是 Compose 状态，直接读 prefs.noticesOff 不会触发重组，
    // 这里用一份本地 state 跟它同步，开关才能立刻反映。
    var noticesOn by remember { mutableStateOf(!prefs.noticesOff) }

    val version = remember { Site.versionName(ctx) }
    val code = remember { Site.versionCode(ctx) }

    // 进页面就先拉一次公告；失败不吵，只写一行提示
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { runCatching { Site.notices() } }
            .onSuccess { notices.value = it }
            .onFailure { noticesHint = "公告没拉到，检查网络后再进一次" }
    }

    PaneShell(onClose) {
        Column(Modifier.fillMaxWidth()) {
            PaneTitle("关于", onClose)

            InkPanel(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            "教务助手",
                            style = if (paper) T.title(22.sp) else androidx.compose.ui.text.TextStyle(
                                fontSize = 22.sp, fontWeight = FontWeight.Black, color = C.fg,
                            ),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (version.isBlank()) "调试包" else "v$version",
                            style = T.num(12.sp, C.accent),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "河南工程学院 · 教务系统客户端　build $code",
                        style = if (paper) T.num(10.sp, C.dim) else androidx.compose.ui.text.TextStyle(
                            fontSize = 10.sp, color = C.dim,
                        ),
                    )
                }
            }

            SectionTitle("更新")
            AppButton(
                onClick = {
                    checking = true
                    checkMsg = ""
                    scope.launch {
                        val r = withContext(Dispatchers.IO) { runCatching { Site.updates() } }
                        checking = false
                        r.onSuccess {
                            update = it
                            prefs.updateAt = System.currentTimeMillis()
                            checkMsg = when {
                                it.latestCode > code -> "有新版本 ${'$'}{it.latest}，去 GitHub 下载"
                                it.latestCode == 0 -> "服务器没有版本信息"
                                else -> "已经是最新版"
                            }
                        }.onFailure { checkMsg = "检查失败，检查网络后再试" }
                    }
                },
                enabled = !checking,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (checking) "检查中…" else "检查更新") }
            if (checkMsg.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                InkNote(checkMsg)
            }
            update?.items?.forEach { rel ->
                Spacer(Modifier.height(10.dp))
                ReleaseCard(rel)
            }

            SectionTitle("公告")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "打开应用时显示公告",
                        style = if (paper) T.body(13.sp) else androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = C.fg),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "不发通知、不加权限；关掉后只在「关于」里看",
                        style = if (paper) T.note(10.5.sp) else androidx.compose.ui.text.TextStyle(fontSize = 10.5.sp, color = C.dim),
                    )
                }
                AppSwitch(checked = noticesOn, onCheckedChange = { on -> noticesOn = on; prefs.noticesOff = !on })
            }
            if (noticesHint.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                InkNote(noticesHint, color = C.warnFg)
            }
            notices.value.forEach { n ->
                Spacer(Modifier.height(8.dp))
                NoticeRow(n) { Site.open(ctx, n.action) }
            }

            SectionTitle("意见反馈")
            AppButton(onClick = onFeedback, modifier = Modifier.fillMaxWidth()) { Text("写一条反馈") }
            Spacer(Modifier.height(8.dp))
            InkNote("反馈会发到 cxywh.cn，只带版本号与机型，不带学号密码。")

            SectionTitle("说明")
            InkNote("课堂数据全部来自学校教务系统，本应用只做展示与整理；成绩、考试、空闲教室以学校系统为准。")
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ReleaseCard(rel: Release) {
    val paper = C.palette.paper
    InkPanel(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(rel.version, style = T.num(14.sp, C.accent))
                Spacer(Modifier.width(8.dp))
                Text(
                    rel.title,
                    style = if (paper) T.head(12.5.sp) else androidx.compose.ui.text.TextStyle(
                        fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = C.fg,
                    ),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (rel.date.isNotBlank()) {
                Text(rel.date, style = T.num(9.5.sp, C.dim))
            }
            rel.notes.forEach { n ->
                Spacer(Modifier.height(3.dp))
                Row {
                    Text("·", style = T.body(11.5.sp, C.accent))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        n,
                        style = if (paper) T.body(11.5.sp, C.fgSub) else androidx.compose.ui.text.TextStyle(
                            fontSize = 11.5.sp, color = C.fgSub,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun NoticeRow(n: Notice, onOpen: () -> Unit) {
    val paper = C.palette.paper
    InkPanel(Modifier.fillMaxWidth().clickable(enabled = n.action.isNotBlank(), onClick = onOpen)) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    n.title,
                    style = if (paper) T.head(12.5.sp) else androidx.compose.ui.text.TextStyle(
                        fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = C.fg,
                    ),
                    modifier = Modifier.weight(1f),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (n.date.isNotBlank()) Text(n.date, style = T.num(9.5.sp, C.dim))
            }
            if (n.body.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    n.body,
                    style = if (paper) T.body(11.5.sp, C.fgSub) else androidx.compose.ui.text.TextStyle(
                        fontSize = 11.5.sp, color = C.fgSub,
                    ),
                )
            }
            if (n.action.isNotBlank() && n.actionText.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(n.actionText, style = T.num(11.sp, C.accent))
            }
        }
    }
}

/** 反馈表单：类型 + 正文 + 可选联系方式 */
@Composable
internal fun FeedbackPane(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val paper = C.palette.paper

    var kind by remember { mutableStateOf(0) }
    var body by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf("") }
    val kinds = listOf("bug" to "问题", "idea" to "建议", "other" to "其它")

    PaneShell(onClose) {
        Column(Modifier.fillMaxWidth()) {
            PaneTitle("意见反馈", onClose)
            InkNote("遇到崩溃、数据不对、想要的功能，都可以写在这里。")

            Spacer(Modifier.height(12.dp))
            InkGroupLabel("类型")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                kinds.forEachIndexed { i, (_, label) ->
                    Chip(label, i == kind) { kind = i }
                }
            }

            Spacer(Modifier.height(14.dp))
            InkGroupLabel("内容")
            Spacer(Modifier.height(8.dp))
            InkField(
                value = body,
                onValueChange = { if (it.length <= 2000) body = it },
                label = "写清楚发生了什么，越具体越好",
                singleLine = false,
                minHeight = 132.dp,
            )

            Spacer(Modifier.height(14.dp))
            InkGroupLabel("联系方式（可不填）")
            Spacer(Modifier.height(8.dp))
            InkField(contact, { if (it.length <= 100) contact = it }, "邮箱 / QQ / 其它")

            Spacer(Modifier.height(16.dp))
            AppButton(
                onClick = {
                    if (body.isBlank()) {
                        done = "先写点内容"
                        return@AppButton
                    }
                    busy = true
                    done = ""
                    val device = "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL} · Android ${android.os.Build.VERSION.RELEASE}"
                    scope.launch {
                        val err = withContext(Dispatchers.IO) {
                            Site.sendFeedback(
                                type = kinds[kind].first,
                                body = body.trim(),
                                contact = contact.trim(),
                                versionName = Site.versionName(ctx),
                                versionCode = Site.versionCode(ctx),
                                device = device,
                            )
                        }
                        busy = false
                        if (err == null) {
                            done = "已经收到，谢谢"
                            body = ""
                            Toast.makeText(ctx, "反馈已提交", Toast.LENGTH_SHORT).show()
                        } else {
                            done = err
                            // 送不出去也别让人白写：复制到剪贴板
                            runCatching {
                                val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                                        as android.content.ClipboardManager
                                cm.setPrimaryClip(android.content.ClipData.newPlainText("反馈", body))
                            }
                            Toast.makeText(ctx, "已复制到剪贴板", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (busy) "提交中…" else "提交") }

            if (done.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                InkNote(done, color = if (done.startsWith("已经")) C.okFg else C.warnFg)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
