package com.cxywh.hauejw

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.outlined.Notifications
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 公告的入口只有两个：
 *  1. 课表页右上角的小喇叭 —— 有新公告时带红点，点开是一份由近到远的列表
 *  2. 「关于」里的公告列表 —— 同样的数据，顺手在那儿也能翻
 *
 * 全程不申请通知权限、也不自动弹横幅：用户不点，就什么都不会打断他。
 */
@Composable
internal fun NoticeBell(unread: Boolean, onClick: () -> Unit) {
    val paper = C.palette.paper
    val shape = RoundedCornerShape(S.corner)
    Box(
        Modifier.size(34.dp)
            .then(
                if (paper) Modifier.border(1.5.dp, C.ink, shape)
                else Modifier.background(C.accentTint, RoundedCornerShape(9.dp)),
            )
            .clip(shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Outlined.Notifications,
            contentDescription = if (unread) "有新公告" else "公告",
            tint = if (paper) C.fg else C.accent,
            modifier = Modifier.size(17.dp),
        )
        // 红点：只是"有没看过的东西"，不显示条数，省得一排数字挤在这颗小按钮上
        if (unread) {
            Box(
                Modifier.align(Alignment.TopEnd).padding(top = 5.dp, end = 5.dp).size(7.dp)
                    .clip(CircleShape).background(C.danger),
            )
        }
    }
}

/** 公告列表：由近到远，点一条弹详情；底部可以彻底关掉 */
@Composable
internal fun NoticesPane(prefs: Prefs, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val paper = C.palette.paper

    var loading by remember { mutableStateOf(true) }
    var items by remember { mutableStateOf<List<Notice>>(emptyList()) }
    var hint by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf<Notice?>(null) }
    val seen = remember { mutableStateOf(prefs.noticesSeen.toSet()) }

    fun load() {
        scope.launch {
            loading = true
            hint = ""
            val r = withContext(Dispatchers.IO) { runCatching { Site.notices() } }
            loading = false
            r.onSuccess { all ->
                items = all.filter { !it.expired() }
                    .sortedWith(compareByDescending<Notice> { it.date }.thenByDescending { it.id })
            }.onFailure { hint = "公告没拉到，检查网络后再试" }
        }
    }

    LaunchedEffect(Unit) { load() }

    PaneShell(onClose) {
        Column(Modifier.fillMaxWidth()) {
            PaneTitle("公告", onClose)

            if (loading) InkNote("正在拉取公告…")
            else if (items.isEmpty()) InkNote(if (hint.isNotBlank()) hint else "暂时没有公告")
            else {
                if (hint.isNotBlank()) {
                    InkNote(hint, color = C.warnFg)
                    Spacer(Modifier.height(8.dp))
                }
                items.forEach { n ->
                    NoticeRow(n, fresh = n.id !in seen.value) {
                        seen.value = seen.value + n.id
                        prefs.noticesSeen = seen.value.toList()
                        detail = n
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                "公告只在打开应用时拉取，不发通知、不加权限。",
                style = if (paper) T.note(10.5.sp) else androidx.compose.ui.text.TextStyle(fontSize = 10.5.sp, color = C.dim),
            )
            Spacer(Modifier.height(10.dp))
            AppTextButton(
                onClick = {
                    prefs.noticesOff = true
                    onClose()
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("不再接收公告", style = T.num(12.sp, C.danger))
            }
            Spacer(Modifier.height(18.dp))
        }
    }

    detail?.let { n ->
        NoticeDetail(n, onDismiss = { detail = null }, onAction = { Site.open(ctx, it.action) })
    }
}

/** 公告详情：弹一层，读完点「知道了」就回去 */
@Composable
private fun NoticeDetail(n: Notice, onDismiss: () -> Unit, onAction: (Notice) -> Unit) {
    val paper = C.palette.paper
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
            InkPanel(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SlashMark(4.dp, 15.dp)
                        Spacer(Modifier.width(9.dp))
                        Text(
                            n.title,
                            style = if (paper) T.head(15.sp) else androidx.compose.ui.text.TextStyle(
                                fontSize = 15.sp, fontWeight = FontWeight.Bold, color = C.fg,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (n.date.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(n.date, style = T.num(10.sp, C.dim))
                    }
                    if (n.body.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            n.body,
                            style = if (paper) T.body(13.sp, C.fg) else androidx.compose.ui.text.TextStyle(
                                fontSize = 13.sp, color = C.fg, lineHeight = 20.sp,
                            ),
                        )
                    }
                    if (n.action.isNotBlank() && n.actionText.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        AppButton(onClick = { onAction(n) }, modifier = Modifier.fillMaxWidth()) {
                            Text(n.actionText)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    AppTextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                        Text("知道了", style = T.num(12.sp, C.fgSub))
                    }
                }
            }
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
                        "接收公告",
                        style = if (paper) T.body(13.sp) else androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = C.fg),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "关掉后不再拉取，课表页的小喇叭也不会亮红点",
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
private fun NoticeRow(n: Notice, fresh: Boolean = false, onOpen: () -> Unit) {
    val paper = C.palette.paper
    InkPanel(Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (fresh) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(C.danger))
                    Spacer(Modifier.width(6.dp))
                }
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
