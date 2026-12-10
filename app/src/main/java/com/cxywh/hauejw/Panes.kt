package com.cxywh.hauejw

// 设置面板与通用小组件。
// 从 MainActivity 拆出来：主文件只留 Activity、Root 与课表主体，这里放侧栏各面板。
// 这些组件用到的私有辅助已在各自文件内放开为 internal。

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import android.Manifest
import android.app.NotificationManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import androidx.compose.ui.text.TextStyle
import android.content.Context
import java.util.Locale

@Composable
internal fun PaneShell(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val paper = C.palette.paper
    val shape = if (paper) RoundedCornerShape(0.dp) else RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    // 让开键盘：窗口已被系统按输入法高度缩过，但输入法自己画的圆角与阴影还会再压住底边（41px）
    // （实测：面板底边 1548，输入法可见上沿 1507）。面板本身永远贴着底部，直接留出这段余量。
    Box(Modifier.fillMaxSize().imePadding().padding(bottom = 20.dp)) {
        Box(Modifier.fillMaxSize().background(Color(0x66000000)).clickable { onClose() })
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .clip(shape)
                .background(C.card)
                .then(
                    when {
                        paper -> Modifier.border(3.dp, C.ink, shape)
                        C.palette.glass -> Modifier.border(1.dp, C.cardBorder, shape)
                        else -> Modifier
                    },
                )
                .heightIn(max = 620.dp)
                .padding(horizontal = 18.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            if (paper) {
                // 抽屉抓手：一条粗墨线，替代圆角带来的"能拖"暗示
                Box(
                    Modifier.align(Alignment.CenterHorizontally)
                        .padding(bottom = 12.dp).width(46.dp).height(4.dp)
                        .background(C.ink.copy(alpha = 0.55f)),
                )
            }
            content()
        }
    }
}

@Composable
internal fun PaneTitle(text: String, onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (C.palette.paper) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SlashMark(5.dp, 15.dp)
                Spacer(Modifier.width(7.dp))
                Text(text, style = T.head(17.5.sp))
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier.border(1.5.dp, C.ink, RoundedCornerShape(S.corner))
                        .clickable { onClose() }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text("关闭", style = T.body(11.5.sp, C.fg))
                }
            }
        } else {
            Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = C.fg)
            Spacer(Modifier.weight(1f))
            Text("关闭", fontSize = 12.5.sp, color = C.dim,
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { onClose() }.padding(6.dp))
        }
    }
}

@Composable
internal fun RowItem(title: String, sub: String? = null, danger: Boolean = false, onClick: () -> Unit) {
    val paper = C.palette.paper
    Column(
        Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = if (paper) 12.dp else 11.dp)
    ) {
        if (paper) {
            Text(title, style = T.body(13.5.sp, if (danger) C.danger else C.fg))
            if (sub != null) {
                Spacer(Modifier.height(2.dp))
                Text(sub, style = T.note(10.5.sp))
            }
        } else {
            Text(title, fontSize = 14.sp, color = if (danger) C.danger else C.fg, fontWeight = FontWeight.Medium)
            if (sub != null) Text(sub, fontSize = 11.sp, color = C.dim)
        }
    }
    Box(
        Modifier.fillMaxWidth().height(if (paper) 1.5.dp else 0.5.dp)
            .background(if (paper) C.ink.copy(alpha = 0.16f) else C.line),
    )
}

@Composable
internal fun Chip(text: String, selected: Boolean, compact: Boolean = false, onClick: () -> Unit) {
    if (C.palette.paper) {
        Box(
            Modifier.padding(end = if (compact) 5.dp else 6.dp, bottom = 6.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(if (selected) C.accent else Color.Transparent)
                .then(
                    if (selected) Modifier
                    else Modifier.border(1.2.dp, C.ink.copy(alpha = 0.32f), RoundedCornerShape(1.dp))
                )
                .clickable { onClick() }
                .padding(horizontal = if (compact) 9.dp else 12.dp, vertical = 6.dp),
        ) {
            Text(
                text,
                style = T.body(if (compact) 11.5.sp else 12.sp, if (selected) C.onAccent else C.fg),
            )
        }
    } else {
        Text(
            text, fontSize = if (compact) 12.sp else 12.5.sp,
            color = if (selected) Color.White else C.fg,
            modifier = Modifier.padding(end = if (compact) 5.dp else 6.dp, bottom = 6.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (selected) C.accent else C.bg)
                .clickable { onClick() }
                .padding(horizontal = if (compact) 9.dp else 12.dp, vertical = 7.dp),
        )
    }
}

@Composable
internal fun WeeksPane(maxWeek: Int, current: Int, todayWeek: Int?, prefs: Prefs, onPick: (Int) -> Unit) {
    PaneShell({ onPick(current) }) {
        PaneTitle("切换周次", { onPick(current) })
        Column {
            for (rowStart in 1..maxWeek step 5) {
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    for (w in rowStart until minOf(rowStart + 5, maxWeek + 1)) {
                        val isCurrent = w == current
                        val isThisWeek = w == todayWeek
                        val paper = C.palette.paper
                        Column(
                            Modifier.weight(1f).padding(end = 6.dp)
                                .clip(RoundedCornerShape(if (paper) 1.dp else 8.dp))
                                .background(
                                    when {
                                        isCurrent -> C.accentTint
                                        paper -> Color.Transparent
                                        else -> C.bg
                                    },
                                )
                                .then(
                                    if (paper) Modifier.border(
                                        if (isCurrent) 1.8.dp else 1.dp,
                                        if (isCurrent) C.accent else C.ink.copy(alpha = 0.25f),
                                        RoundedCornerShape(1.dp),
                                    ) else Modifier
                                )
                                .clickable { prefs.lastWeek = w; onPick(w) }
                                .padding(vertical = 9.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (paper) {
                                Text(
                                    "$w",
                                    style = T.num(14.sp, if (isCurrent) C.accent else C.fg),
                                )
                                Text(
                                    if (isThisWeek) "本周" else " ",
                                    style = T.body(8.5.sp, C.accent),
                                )
                            } else {
                                Text(
                                    "$w",
                                    fontSize = 13.5.sp,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isCurrent) C.accent else C.fg,
                                )
                                Text(
                                    if (isThisWeek) "本周" else " ",
                                    fontSize = 8.5.sp, color = C.accent,
                                )
                            }
                        }
                    }
                    for (w in minOf(rowStart + 5, maxWeek + 1)..rowStart + 4) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

// ─────────────────────── 常用功能：分组卡片 ───────────────────────

/** 一张功能卡：标题 + 一句话说明，整块可点 */
private data class Tool(
    val title: String, val sub: String, val danger: Boolean = false, val onClick: () -> Unit,
)

@Composable
private fun ToolCard(t: Tool, modifier: Modifier = Modifier) {
    val paper = C.palette.paper
    val corner = if (paper) 1.dp else 12.dp
    // 纸墨版给右下角一块实色错位当硬阴影，卡片才不是贴在纸上的贴纸
    val shaper = RoundedCornerShape(corner)
    Box(modifier.padding(end = if (paper) 2.dp else 0.dp, bottom = if (paper) 2.dp else 0.dp)) {
        if (paper) Box(Modifier.matchParentSize().offset(2.dp, 2.dp).background(C.shadow))
        Column(
            Modifier.fillMaxWidth()
                .clip(shaper)
                .background(if (t.danger) C.dangerBg else C.card)
                .border(
                    if (paper) 1.5.dp else 1.dp,
                    when {
                        paper && t.danger -> C.danger.copy(alpha = 0.55f)
                        paper -> C.ink
                        t.danger -> Color.Transparent
                        else -> C.cardBorder
                    },
                    shaper,
                )
                .clickable { t.onClick() }
                .padding(horizontal = 12.dp, vertical = 11.dp),
        ) {
        if (paper) {
            Text(
                t.title, style = T.head(13.5.sp, if (t.danger) C.danger else C.fg),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                t.sub, style = T.note(10.5.sp),
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        } else {
            Text(
                t.title, fontSize = 13.5.sp, fontWeight = FontWeight.Medium,
                color = if (t.danger) C.danger else C.fg,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                t.sub, fontSize = 11.sp, color = C.dim,
                maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 15.sp,
            )
        }
    }
    }
}

/** 两列铺卡片；一组里剩单张时让它占满整行，别在右边留一块空 */
@Composable
private fun ToolGrid(items: List<Tool>) {
    items.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth()) {
            ToolCard(row[0], Modifier.weight(1f))
            if (row.size > 1) {
                Spacer(Modifier.width(8.dp))
                ToolCard(row[1], Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun GroupLabel(text: String) {
    if (C.palette.paper) {
        // 分组名走「斜杠小标题」的小号版：一条短墨线 + 字距拉开的标签字
        Row(
            Modifier.padding(start = 2.dp, top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(14.dp).height(1.5.dp).background(C.ink))
            Spacer(Modifier.width(7.dp))
            // 这里的中文分组名不能进 Oswald 家族（只在拉丁字形里有字重），走系统字体
            Text(
                text,
                style = TextStyle(
                    fontSize = 10.5.sp, fontWeight = FontWeight.Bold,
                    color = C.fgSub, letterSpacing = 1.1.sp,
                ),
            )
        }
    } else {
        Text(
            text, fontSize = 11.5.sp, color = C.dim,
            modifier = Modifier.padding(start = 2.dp, top = 14.dp, bottom = 7.dp),
        )
    }
}

@Composable
internal fun ToolsPane(
    onTheme: () -> Unit, onWeeks: () -> Unit, onChanges: () -> Unit, onRemind: () -> Unit,
    onScores: () -> Unit,
    onExams: () -> Unit,
    onAccounts: () -> Unit,
    onWidget: () -> Unit,
    onEcho: () -> Unit,
    onFee: () -> Unit,
    onLoginAgain: () -> Unit, onLogout: () -> Unit, onClose: () -> Unit,
) {
    PaneShell(onClose) {
        PaneTitle("常用功能", onClose)

        GroupLabel("学习")
        ToolGrid(
            listOf(
                Tool("我的成绩", "GPA、学分、成绩明细", onClick = onScores),
                Tool("考试信息", "时间、地点、座位", onClick = onExams),
                Tool("周次总览", "整学期每周怎么排", onClick = onWeeks),
                Tool("本地修改", "改课名、去掉某次课", onClick = onChanges),
                Tool("课前提醒", "提前多久、怎么提醒", onClick = onRemind),
            )
        )

        GroupLabel("生活")
        ToolGrid(
            listOf(
                Tool("电费查询", "宿舍剩余电量，可定时查询与预警", onClick = onFee),
            )
        )

        GroupLabel("桌面")
        ToolGrid(
            listOf(
                Tool("桌面小组件", "开关、形态、添加", onClick = onWidget),
                Tool("回声洞", "底部那句话、编辑内容", onClick = onEcho),
            )
        )

        GroupLabel("账号与外观")
        ToolGrid(
            listOf(
                Tool("外观主题", "纸墨、经典", onClick = onTheme),
                Tool("切换账号", "多个账号各存各的", onClick = onAccounts),
                Tool("重新登录", "清掉登录态再登一次", onClick = onLoginAgain),
                Tool("退出并清除缓存", "本地修改会保留", danger = true, onClick = onLogout),
            )
        )
    }
}

// ─────────────────────── 桌面小组件 ───────────────────────

/** 渲染时记下的实际尺寸（"320x165|110x110"，dp）→ 给人看的一句话；空串返回 null */
private fun sizeText(raw: String): String? {
    val pairs = raw.split("|").mapNotNull { s ->
        val p = s.split("x")
        val w = p.getOrNull(0)?.toIntOrNull()
        val h = p.getOrNull(1)?.toIntOrNull()
        if (w != null && h != null) "${dpToCells(w)}×${dpToCells(h)} → " to "$w×$h dp" else null
    }
    if (pairs.isEmpty()) return null
    return "桌面上的卡片现在是 " + pairs.joinToString("、") { it.first + "（约 " + it.second + "）" }
}

/** 卡片画法选项：id、显示名、要请桌面调成的格宽（0 = 不动桌面上的尺寸，只换画法） */
private val WIDGET_FORMS = listOf(
    Triple("auto", "自动", 0),
    Triple("wide", "4×2 详细", 4),
    Triple("small", "2×2 简版", 2),
)

@Composable
internal fun WidgetPane(prefs: Prefs, onEcho: () -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var on by remember { mutableStateOf(prefs.widgetOn) }
    var form by remember { mutableStateOf(prefs.widgetForm) }
    var sizeHint by remember { mutableStateOf(sizeText(prefs.lastWidgetSize)) }

    PaneShell(onClose) {
        PaneTitle("桌面小组件", onClose)

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("启用小组件", fontSize = 13.5.sp, color = C.fg)
            Spacer(Modifier.weight(1f))
            AppSwitch(
                checked = on,
                onCheckedChange = { v ->
                    on = v
                    prefs.widgetOn = v
                    HaueWidget.refresh(ctx)
                },
            )
        }
        Text(
            "关掉后不再定时刷新，卡片上显示「已关闭」；桌面上那一块要移除，请在桌面长按它删掉",
            fontSize = 11.sp, color = C.dim,
        )

        Spacer(Modifier.height(14.dp))
        Text("卡片画法", fontSize = 13.5.sp, color = C.fg)
        sizeHint?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, fontSize = 11.5.sp, color = C.dim)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            WIDGET_FORMS.forEach { (id, label, cells) ->
                Chip(label, form == id) {
                    form = id
                    prefs.widgetForm = id
                    HaueWidget.resize(ctx, cells) // 顺手请桌面调尺寸；「自动」是 0，不动它
                    HaueWidget.refresh(ctx)
                    sizeHint = sizeText(prefs.lastWidgetSize)
                }
                Spacer(Modifier.width(6.dp))
            }
        }
        Text(
            "「自动」跟着桌面上的实际宽度走：窄到 2 格就自动变简版。" +
                "想改桌面那块的大小，长按卡片拖它的边或角——系统不给应用这个权限，只能手拖。" +
                "拖成 2 格后，「自动」会跟着换成简版。",
            fontSize = 11.sp, color = C.dim,
        )

        Spacer(Modifier.height(14.dp))
        AppButton(
            onClick = { HaueWidget.pin(ctx) },
            colors = appButtonColors(),
            modifier = Modifier.fillMaxWidth().height(44.dp),
        ) { Text("添加到桌面") }
        Spacer(Modifier.height(5.dp))
        Text("桌面上没有它时点这里，系统会弹出添加面板。", fontSize = 11.sp, color = C.dim)

        Spacer(Modifier.height(12.dp))
        RowItem("回声洞", "小组件底部那句话：开关与内容编辑", onClick = onEcho)
    }
}

// ─────────────────────── 回声洞：设置 ───────────────────────

@Composable
internal fun EchoPane(prefs: Prefs, onEdit: () -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var on by remember { mutableStateOf(prefs.echoOn) }
    var note by remember { mutableStateOf<String?>(null) }
    val count = remember { Echo.parse(Echo.readRaw(ctx)).size }

    PaneShell(onClose) {
        PaneTitle("回声洞", onClose)
        Text("在课表小组件底部单独占一块，轮流显示你自己写的话。", fontSize = 11.5.sp, color = C.dim)
        Spacer(Modifier.height(10.dp))

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("显示回声洞", fontSize = 13.5.sp, color = C.fg)
            Spacer(Modifier.weight(1f))
            AppSwitch(
                checked = on,
                onCheckedChange = { v ->
                    on = v
                    prefs.echoOn = v
                    HaueWidget.refresh(ctx)
                },
            )
        }
        Text("小组件总开关关着时也不显示（在「桌面小组件」里）。", fontSize = 11.sp, color = C.dim)

        Spacer(Modifier.height(14.dp))
        RowItem(
            "编辑内容",
            if (count == 0) "现在一句都识别不出。" else "已识别 $count 句",
            onClick = onEdit,
        )

        Spacer(Modifier.height(8.dp))
        Text(
            "换句节奏：先播约半秒的故障动画，整句显示完整后停 5 秒，然后换下一条。" +
                "长句子会自动缩小字号，把小组件拖高一点能放更大的字。",
            fontSize = 11.5.sp, color = C.dim,
        )

        Spacer(Modifier.height(10.dp))
        AppTextButton(
            onClick = { HaueWidget.echoNow(ctx); note = "已让小组件换一条（会播一次故障动画）" },
            modifier = Modifier.fillMaxWidth().height(44.dp),
        ) { Text("立刻换一句", color = C.accent) }
        note?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, fontSize = 11.5.sp, color = C.okFg)
        }

        Spacer(Modifier.height(6.dp))
        Text(
            "文件位置（也可以用文件管理器直接改）：\nAndroid/data/com.cxywh.hauejw/files/" + Echo.FILE_NAME,
            fontSize = 10.5.sp, color = C.dim,
        )
    }
}

// ─────────────────────── 回声洞：内容编辑 ───────────────────────

@Composable
internal fun EchoEditorPane(onClose: () -> Unit) {
    val ctx = LocalContext.current
    var text by remember { mutableStateOf(Echo.readRaw(ctx)) }
    var note by remember { mutableStateOf<String?>(null) }
    val list = remember(text) { Echo.parse(text) }

    // 文件不在（装完还没保存过）就先按包内默认内容建出来，用户去文件管理器能直接找到它
    LaunchedEffect(Unit) { Echo.ensureFile(ctx) }

    PaneShell(onClose) {
        PaneTitle("编辑回声洞内容", onClose)

        Text(
            "写法：\"要显示的内容\";   引号里才是正文，分号或换行断句。\n" +
                "中英文引号和分号都认，也认「」；整句一个引号都没写就整句照显示。",
            fontSize = 11.sp, color = C.dim,
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = text, onValueChange = { text = it },
            label = { Text("jwzs.txt") },
            // 收在 8~12 行：键盘弹起时框里的字、「已识别 N 句」和保存按钮能一起留在键盘上方，
            // 边改边看得见（整块面板会随键盘上移）；再多就靠框内自己滚
            minLines = 8, maxLines = 12,
            colors = appFieldColors(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 300.dp),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (list.isEmpty()) "现在一句也识别不出。" else "已识别 ${list.size} 句",
            fontSize = 11.5.sp, color = if (list.isEmpty()) C.warnFg else C.dim,
        )
        list.take(2).forEach { s ->
            Text("· " + s, fontSize = 11.sp, color = C.dim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        note?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, fontSize = 11.5.sp, color = C.okFg)
        }

        Spacer(Modifier.height(12.dp))
        Row {
            AppButton(
                onClick = {
                    val cut = Echo.save(ctx, text)
                    note = if (cut) "已保存（超出上限的部分被截掉了）" else "已保存，小组件马上换用新内容"
                    HaueWidget.refresh(ctx)
                },
                colors = appButtonColors(),
                modifier = Modifier.weight(1f).height(44.dp),
            ) { Text("保存") }
            Spacer(Modifier.width(10.dp))
            AppTextButton(
                onClick = {
                    val d = Echo.defaultText(ctx)
                    Echo.save(ctx, d)
                    text = d
                    note = "已恢复成默认内容"
                    HaueWidget.refresh(ctx)
                },
                modifier = Modifier.weight(1f).height(44.dp),
            ) { Text("恢复默认", color = C.dim) }
        }
    }
}

@Composable
internal fun ImportPane(
    tt: Timetable, edits: EditLayer,
    week: Int, maxWeek: Int,
    onPickFile: () -> Unit,
    onExport: (String, String) -> Unit,
    onExportImage: (String, ByteArray) -> Unit,
    onUseServer: () -> Unit,
    onDropImported: () -> Unit,
    onClearEdits: () -> Unit,
    onChanges: () -> Unit,
    onClose: () -> Unit,
) {
    PaneShell(onClose) {
        PaneTitle("导入 / 导出 / 编辑", onClose)
        Text(
            "当前显示：" + if (tt.source == Source.IMPORTED) "导入的课表（${tt.courses.size} 节）" else "教务系统课表（${tt.courses.size} 节）",
            fontSize = 12.sp, color = C.dim,
        )
        Spacer(Modifier.height(10.dp))
        RowItem("从文件导入课表", "支持 JSON / CSV / ICS", onClick = onPickFile)
        RowItem("导出为图片", onClick = {
            runCatching { TimetableImage.render(tt, week, maxWeek) }.onFailure { e -> Diag.record("Panes.ImportPane", e) }
                .onSuccess { onExportImage("课表-第${week}周.png", it) }
        })
        RowItem("导出为 JSON", "可被本 App 无损再导入",
            onClick = { onExport("课表.json", TimetableCodec.toJson(tt)) })
        Spacer(Modifier.height(6.dp))
        RowItem("本地修改（${edits.ops.size} 条）", onClick = onChanges)
        RowItem("清空本地修改", "恢复成原始课表", danger = true, onClick = onClearEdits)
        if (tt.source == Source.IMPORTED) {
            RowItem("切回教务系统课表", null, onClick = onUseServer)
        } else {
            RowItem("删除导入的课表", danger = true, onClick = onDropImported)
        }
    }
}

@Composable
internal fun ChangesPane(edits: EditLayer, base: Timetable, onClearFor: (String) -> Unit, onClearAll: () -> Unit, onClose: () -> Unit) {
    PaneShell(onClose) {
        PaneTitle("本地修改（${edits.ops.size} 条）", onClose)
        if (edits.isEmpty) {
            Text("还没有做过修改。长按课表里的任意一节课即可改名、移除或调时间。", fontSize = 12.5.sp, color = C.dim)
        } else {
            val names = base.courses.associate { it.key to it.name }
            edits.ops.groupBy { it.key }.forEach { (key, list) ->
                Text(names[key] ?: key, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = C.fg)
                list.forEach { op ->
                    Text("· " + op.describe(names[key] ?: "该课程"), fontSize = 11.5.sp, color = C.dim)
                }
                Text(
                    "撤销这门课的修改", fontSize = 12.sp, color = C.danger,
                    modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)
                        .clip(RoundedCornerShape(6.dp)).background(C.dangerBg)
                        .clickable { onClearFor(key) }.padding(horizontal = 10.dp, vertical = 5.dp),
                )
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(6.dp))
            RowItem("清空全部修改", null, danger = true, onClick = onClearAll)
        }
    }
}

@Composable
internal fun RemindPane(prefs: Prefs, tt: Timetable?, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var enabled by remember { mutableStateOf(prefs.remindEnabled) }
    var minutes by remember { mutableStateOf(prefs.remindMinutes) }
    var style by remember { mutableStateOf(prefs.remindStyle) }
    var note by remember { mutableStateOf<String?>(null) }
    var permitted by remember {
        mutableStateOf(NotificationManagerCompat.from(ctx).areNotificationsEnabled())
    }
    // Android 13+ 不申请 POST_NOTIFICATIONS 就默认关闭，开关开了也发不出来
    val askPerm = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permitted = granted && NotificationManagerCompat.from(ctx).areNotificationsEnabled()
        note = if (permitted) "通知权限已开启。"
        else "系统没给通知权限，提醒发不出来——可到「本应用通知设置」里手动打开。"
    }
    val buttonColors = appButtonColors()

    PaneShell(onClose) {
        PaneTitle("课前提醒", onClose)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("开启提醒", fontSize = 14.sp, color = C.fg)
            Spacer(Modifier.width(12.dp))
            AppSwitch(
                checked = enabled,
                onCheckedChange = { on ->
                    enabled = on
                    if (on && !permitted) askPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
                },
            )
        }
        Spacer(Modifier.height(12.dp))

        Text("提醒方式", fontSize = 14.sp, color = C.fg)
        Spacer(Modifier.height(8.dp))
        Row {
            Chip("消息通知", style == Reminder.STYLE_NOTIFY) { style = Reminder.STYLE_NOTIFY }
            Spacer(Modifier.width(8.dp))
            Chip("闹钟", style == Reminder.STYLE_ALARM) { style = Reminder.STYLE_ALARM }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            if (style == Reminder.STYLE_ALARM) "到点整屏弹出并响铃，点「知道了」才消失。"
            else "到点只弹一条横幅通知，不打断你手头的事。",
            fontSize = 11.sp, color = C.dim,
        )
        Spacer(Modifier.height(14.dp))

        Text("提前时间", fontSize = 14.sp, color = C.fg)
        Spacer(Modifier.height(8.dp))
        Row {
            listOf(10, 20, 30, 45).forEach { m ->
                Chip("${m}分", minutes == m) { minutes = m }
            }
        }
        Spacer(Modifier.height(12.dp))

        // 状态：明确说清"现在到底会不会响"，别让开关变成假的
        val n = remember(tt, minutes, style, enabled) {
            if (tt != null && enabled) Reminder.plan(tt, minutes, style).size else 0
        }
        val status = when {
            !enabled -> "当前关闭，不会提醒。"
            !permitted -> "开关已开，但系统没有通知权限，提醒发不出来。"
            n == 0 -> "已开启，但未来两周没排到课（课表可能还没加载）。"
            else -> "已开启：已排 $n 条提醒（未来两周），每节课各发一条。" +
                if (style == Reminder.STYLE_ALARM) "方式：闹钟（整屏 + 铃声）。"
                else "方式：消息（横幅通知）。"
        }
        Text(status, fontSize = 11.5.sp, color = if (enabled && !permitted) C.danger else C.dim)
        note?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, fontSize = 11.5.sp, color = C.okFg)
        }
        Spacer(Modifier.height(12.dp))

        if (!permitted) {
            AppButton(
                onClick = { askPerm.launch(Manifest.permission.POST_NOTIFICATIONS) },
                colors = buttonColors,
                modifier = Modifier.fillMaxWidth().height(44.dp),
            ) { Text("允许通知权限") }
            Spacer(Modifier.height(8.dp))
        }

        AppButton(
            onClick = {
                if (!permitted) askPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
                else {
                    Reminder.testIn(ctx, prefs, style, 5)
                    note = if (style == Reminder.STYLE_ALARM)
                        "已排一条测试提醒：5 秒后会整屏弹出并响铃。"
                    else
                        "已排一条测试提醒：5 秒后会弹一条通知。收不到就是系统在拦（多半是省电策略）。"
                }
            },
            colors = buttonColors,
            modifier = Modifier.fillMaxWidth().height(44.dp),
        ) { Text("发一条测试提醒（5 秒后）") }
        Spacer(Modifier.height(8.dp))

        AppButton(
            onClick = {
                prefs.remindEnabled = enabled
                prefs.remindMinutes = minutes
                prefs.remindStyle = style
                Reminder.reschedule(ctx, tt, prefs)
                onClose()
            },
            colors = buttonColors,
            modifier = Modifier.fillMaxWidth().height(44.dp),
        ) { Text("保存") }

        Spacer(Modifier.height(12.dp))
        Text(
            "提醒由系统闹钟唤醒后发通知，不需要 App 挂在后台，已排满未来两周。",
            fontSize = 11.sp, color = C.dim,
        )

        // 只在「全屏接管」确实没授权时才提示 —— 已授权就不占地方、不说废话
        if (Build.VERSION.SDK_INT >= 34 &&
            !NotificationManagerCompat.from(ctx).canUseFullScreenIntent()
        ) {
            Spacer(Modifier.height(6.dp))
            Text(
                "闹钟模式还差一项「全屏接管」授权：现在会亮屏响铃，但不会自动弹出界面。",
                fontSize = 11.sp, color = C.danger,
            )
            AppTextButton(
                onClick = {
                    runCatching {
                        ctx.startActivity(
                            Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
                                .setData(android.net.Uri.parse("package:" + ctx.packageName))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }.onFailure { e -> Diag.record("Panes.RemindPane", e) }
                },
            ) { Text("去允许全屏接管", fontSize = 12.sp, color = C.accent) }
        }
        Spacer(Modifier.height(8.dp))
        AppTextButton(
            onClick = {
                runCatching {
                    ctx.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }.onFailure { e -> Diag.record("Panes.RemindPane", e) }
            },
        ) { Text("打开本应用的通知设置", fontSize = 12.sp, color = C.accent) }
    }
}

@Composable
internal fun AllCoursesPane(tt: Timetable, onClose: () -> Unit) {
    PaneShell(onClose) {
        PaneTitle("本学期全部课程（${tt.courses.size} 门）", onClose)
        tt.courses.forEach { c ->
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text(c.name, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = C.fg)
                Text(c.fullText, fontSize = 11.5.sp, color = C.dim)
            }
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(C.line))
        }
    }
}

@Composable
internal fun MenusPane(menus: Map<String, String>, onClose: () -> Unit) {
    PaneShell(onClose) {
        PaneTitle("学校菜单入口（${menus.size} 项）", onClose)
        if (menus.isEmpty()) {
            Text(
                "还没抓到。登录成功后 App 会自动解析首页菜单并存下来；\n抓不到时「常用页面直达」用通用入口，可能对不上学校版本。",
                fontSize = 12.sp, color = C.dim,
            )
        } else {
            Text("这些是登录时从学校首页菜单里抓到的真实入口，直达页就用它们。", fontSize = 11.5.sp, color = C.dim)
            Spacer(Modifier.height(8.dp))
            menus.entries.sortedBy { it.key }.forEach { (name, path) ->
                Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Text(name, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = C.fg)
                    Text(path, fontSize = 10.5.sp, color = C.dim)
                }
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(C.line))
            }
        }
    }
}

@Composable
internal fun ThemePane(
    prefs: Prefs,
    onPick: (String) -> Unit,
    onAccent: (String) -> Unit,
    onClose: () -> Unit,
) {
    val cur = C.palette
    val night = cur.dark
    val paper = cur.paper
    PaneShell(onClose) {
        PaneTitle("外观与显示", onClose)

        SlashHeader("个性", "PERSONALITY")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            PersonalityCard("纸墨", "MANGA", SkinKind.PAPER, night, cur.skin == SkinKind.PAPER, Modifier.weight(1f)) {
                onPick(if (night) "ink-night" else "ink")
            }
            PersonalityCard("方块", "PIXEL", SkinKind.PIXEL, night, cur.skin == SkinKind.PIXEL, Modifier.weight(1f)) {
                onPick(if (night) "mc-night" else "mc")
            }
            PersonalityCard("经典", "CLASSIC", SkinKind.PLAIN, night, cur.skin == SkinKind.PLAIN, Modifier.weight(1f)) {
                onPick(if (night) "dark" else "light")
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "纸墨是米色纸面 + 墨线硬边；方块是石头 GUI + 倒角槽位；经典是原来的圆角卡片。三种都能切白天/夜晚。",
            style = T.note(11.sp),
        )

        Spacer(Modifier.height(14.dp))
        SlashHeader("强调色", "ACCENT")
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ACCENTS.forEach { (hex, c) ->
                AccentSwatch(
                    c,
                    on = if (prefs.accent.isBlank()) c == cur.accent
                    else prefs.accent.equals(hex, ignoreCase = true),
                    soft = prefs.accent.isBlank(),
                ) { onAccent(hex) }
                Spacer(Modifier.width(10.dp))
            }
            Box(Modifier.weight(1f))
            Text(
                "默认",
                style = T.body(11.sp, if (prefs.accent.isBlank()) C.accent else C.dim),
                modifier = Modifier.border(1.5.dp, C.ink.copy(alpha = 0.4f), RoundedCornerShape(S.corner))
                    .clickable { onAccent("") }
                    .padding(horizontal = 9.dp, vertical = 6.dp),
            )
        }

        Spacer(Modifier.height(16.dp))
        SlashHeader("纸张", "PAPER")
        InkSegmented(
            options = listOf("白天", "夜晚"),
            selected = if (night) 1 else 0,
            onSelect = { i ->
                onPick(
                    when (cur.skin) {
                        SkinKind.PAPER -> if (i == 1) "ink-night" else "ink"
                        SkinKind.PIXEL -> if (i == 1) "mc-night" else "mc"
                        SkinKind.PLAIN -> if (i == 1) "dark" else "light"
                    },
                )
            },
        )
        Spacer(Modifier.height(10.dp))
        InkNote("主题只影响显示，不影响课表数据；切完桌面小组件会跟着刷新。")
        Spacer(Modifier.height(6.dp))
    }
}

/** 强调色候选。跟纸墨的印刷色系对齐：朱红、靛蓝、赭黄、青、墨 */
private val ACCENTS = listOf(
    "#D8232E" to Color(0xFFD8232E),
    "#1D4CD6" to Color(0xFF1D4CD6),
    "#DCA83B" to Color(0xFFDCA83B),
    "#2E8C86" to Color(0xFF2E8C86),
    "#1C150D" to Color(0xFF1C150D),
)

/**
 * 强调色色块。on=当前生效（可能是自定义的，也可能只是皮肤自带），soft=不是用户显式选的，勾淡一点。
 */
@Composable
private fun AccentSwatch(c: Color, on: Boolean, soft: Boolean = false, onClick: () -> Unit) {
    val lum = 0.2126f * c.red + 0.7152f * c.green + 0.0722f * c.blue
    val shape = RoundedCornerShape(S.corner)
    Box(
        Modifier.size(34.dp)
            // 描边故意走 ink，而不是按颜色调透明度：最后一个色块本身就是近黑的墨色，
            // 没有一圈米白描边时在暗底上等于消失。
            .then(
                if (on) Modifier.border(2.5.dp, C.ink, shape)
                else Modifier.border(1.5.dp, C.ink.copy(alpha = 0.55f), shape),
            )
            .background(c)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        if (on) {
            val mark = if (lum > 0.55f) Color(0xFF1C150D) else Color.White
            Box(
                Modifier.size(15.dp).background(mark.copy(alpha = if (soft) 0.45f else 1f), shape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "✓", fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    color = if (mark == Color.White) Color(0xFF14110C) else Color.White,
                )
            }
        }
    }
}

/**
 * 个性预览卡：不渲染真界面，只画个缩略示意（纸面色块 vs 圆角卡片），
 * 选中态是参考图那种"朱红描边 + 左上角勾"。
 */
@Composable
private fun PersonalityCard(
    title: String,
    en: String,
    kind: SkinKind,
    night: Boolean,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(S.corner)
    val paper = kind == SkinKind.PAPER
    val pixel = kind == SkinKind.PIXEL
    val pvBg = when {
        paper -> if (night) Color(0xFF1F1B15) else Color(0xFFF9F5E9)
        pixel -> if (night) Color(0xFF1B1B1B) else Color(0xFFC6C6C6)
        else -> if (night) Color(0xFF0E1015) else Color(0xFFEFF2F7)
    }
    val pvInk = if (night) Color(0xFFEDE3CC) else Color(0xFF1C150D)
    val pvAccent = when {
        paper -> if (night) Color(0xFFE4434A) else Color(0xFFD8232E)
        pixel -> if (night) Color(0xFF6BC24A) else Color(0xFF3C8527)
        else -> if (night) Color(0xFF8B95FF) else Color(0xFF4F46E5)
    }
    val pvCard = if (night) Color(0xFF171A21) else Color(0xFFFCFDFF)

    Column(
        modifier
            .then(
                if (selected) Modifier.border(2.5.dp, C.accent, shape)
                else Modifier.border(1.5.dp, C.ink.copy(alpha = 0.30f), shape),
            )
            .background(C.card)
            .clickable { onClick() }
            .padding(7.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().height(58.dp)
                .then(
                if (pixel) Modifier.border(2.dp, Color.Black, RoundedCornerShape(0.dp))
                else if (paper) Modifier.border(1.5.dp, pvInk, RoundedCornerShape(1.dp))
                else Modifier,
            )
                .background(pvBg)
                .padding(8.dp),
        ) {
            if (pixel) {
                // 方块：三列带内凹倒角的槽位，其中两格插着实色方块
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(Modifier.fillMaxWidth().height(5.dp)) {
                        Box(Modifier.width(16.dp).fillMaxHeight().background(pvAccent))
                        Spacer(Modifier.width(3.dp))
                        Box(Modifier.weight(1f).fillMaxHeight().background(if (night) Color(0xFFE6E6E6) else Color.White))
                    }
                    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        repeat(3) { col ->
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                repeat(3) { row ->
                                    val filled = (col == 0 && row == 0) || (col == 2 && row == 1)
                                    val slotBg = if (night) Color(0xFF3A3A3A) else Color(0xFF8B8B8B)
                                    Box(
                                        Modifier.fillMaxWidth().height(if (row == 2) 10.dp else 11.dp)
                                            .background(if (filled) (if (col == 0) Color(0xFF2E4BA8) else Color(0xFFA32B2B)) else slotBg)
                                            .border(1.dp, Color.Black),
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (paper) {
                // 纸墨：画成一张缩小的课表 —— 顶部朱红色块 + 三列带墨框的课格
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxWidth().height(4.dp)) {
                        Box(Modifier.width(14.dp).fillMaxHeight().background(pvAccent))
                        Spacer(Modifier.width(3.dp))
                        Box(Modifier.weight(1f).fillMaxHeight().background(pvInk))
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        repeat(3) { col ->
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                repeat(if (col == 1) 2 else 1) { row ->
                                    Row(
                                        Modifier.fillMaxWidth().height(if (col == 1) 17.dp else 26.dp)
                                            .background(if (night) Color(0xFF2A251C) else Color(0xFFFFFCF2))
                                            .border(1.dp, pvInk),
                                    ) {
                                        Box(
                                            Modifier.width(2.dp).fillMaxHeight()
                                                .background(if (col == 0) pvAccent else pvInk.copy(alpha = 0.75f)),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // 经典：圆角白底 + 一条主色短线
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.weight(1f).fillMaxHeight().background(pvCard, RoundedCornerShape(8.dp))
                            .padding(7.dp),
                    ) {
                        Column {
                            Box(Modifier.width(16.dp).height(7.dp).background(pvAccent, RoundedCornerShape(4.dp)))
                            Spacer(Modifier.height(6.dp))
                            Box(Modifier.fillMaxWidth(0.7f).height(4.dp).background(pvInk.copy(alpha = 0.25f), RoundedCornerShape(2.dp)))
                        }
                    }
                }
            }
            if (selected) {
                Box(
                    Modifier.size(16.dp).background(pvAccent),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("✓", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(title, style = T.head(14.sp))
        Text(en, style = T.label(8.5.sp, C.fgSub), maxLines = 1)
    }
}

@Composable
internal fun DetailPane(c: Course, week: Int, onEdit: () -> Unit, onClose: () -> Unit) {
    PaneShell(onClose) {
        PaneTitle(c.name, onClose)
        DetailLine("教师", c.teacher)
        DetailLine("教室", c.roomText)
        DetailLine("时间", if (c.isPractice) "集中实践（整周）" else "${c.timeText}（${Slots.of(c.startSlot)?.begin ?: ""}-${Slots.of(c.endSlot)?.end ?: ""}）")
        DetailLine("周次", c.weekText)
        if (c.credit.isNotBlank()) DetailLine("学分", c.credit)
        if (c.category.isNotBlank()) DetailLine("类别", c.category + c.kind)
        if (c.exam.isNotBlank()) DetailLine("考核", c.exam)
        if (c.className.isNotBlank()) DetailLine("教学楼", c.className)
        Spacer(Modifier.height(14.dp))
        if (C.palette.paper) {
            InkButton("编辑这节课", modifier = Modifier.fillMaxWidth(), onClick = onEdit)
        } else {
            AppButton(
                onClick = onEdit,
                colors = appButtonColors(),
                modifier = Modifier.fillMaxWidth().height(44.dp),
            ) { Text("编辑这节课") }
        }
    }
}

@Composable
internal fun DetailLine(k: String, v: String) {
    if (v.isBlank()) return
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(k, fontSize = 12.5.sp, color = C.dim, modifier = Modifier.width(64.dp))
        Text(v, fontSize = 12.5.sp, color = C.fg)
    }
}

@Composable
internal fun EditMenuPane(
    course: Course, week: Int, edits: EditLayer,
    onRename: () -> Unit, onMove: () -> Unit,
    onOp: (EditOp) -> Unit, onClearFor: () -> Unit, onClose: () -> Unit,
) {
    PaneShell(onClose) {
        PaneTitle("编辑这节课", onClose)
        Text(course.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = C.fg)
        Text(
            "第 ${week} 周 · ${course.timeText} · ${course.weekText}" + if (course.teacher.isNotBlank()) " · ${course.teacher}" else "",
            fontSize = 11.5.sp, color = C.dim,
        )
        Spacer(Modifier.height(12.dp))
        RowItem("重命名课名", "该课程所有周的显示名一起改", onClick = onRename)
        RowItem("从本周移除这节课", onClick = {
            onOp(EditOp(EditKind.REMOVE_THIS, course.key, week = week, day = course.dayOfWeek, start = course.startSlot, end = course.endSlot))
        })
        RowItem("从本周移除这门课", onClick = {
            onOp(EditOp(EditKind.REMOVE_WEEK_ALL, course.key, week = week))
        })
        RowItem("从本学期移除这门课", danger = true, onClick = {
            onOp(EditOp(EditKind.REMOVE_SEM, course.key))
        })
        RowItem("调整上课时间", "可选「只改这一次」或「本学期这门课全部」", onClick = onMove)
        if (edits.forKey(course.key).isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            RowItem("撤销这门课的本地修改", danger = true, onClick = onClearFor)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "这些改动只存在本机，不影响教务系统的数据；「导入/编辑 → 本地修改」里可随时撤销。",
            fontSize = 11.sp, color = C.dim,
        )
    }
}

@Composable
internal fun RenamePane(course: Course, edits: EditLayer, onDone: (String) -> Unit, onClose: () -> Unit) {
    val shown = edits.renamedKey(course.key) ?: course.name
    var text by remember { mutableStateOf(shown) }
    PaneShell(onClose) {
        PaneTitle("重命名课名", onClose)
        Text("原名：${course.name}", fontSize = 12.sp, color = C.dim)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = text, onValueChange = { text = it },
            label = { Text("显示名称") }, singleLine = true,
            colors = appFieldColors(), modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        Text("留空则保持原名；改名后课表里这门课的所有周都会显示新名字。", fontSize = 11.sp, color = C.dim)
        Spacer(Modifier.height(14.dp))
        Row {
            AppButton(
                onClick = { if (text.isNotBlank()) onDone(text.trim()) else onClose() },
                colors = appButtonColors(),
                modifier = Modifier.weight(1f).height(44.dp),
            ) { Text("保存") }
            Spacer(Modifier.width(10.dp))
            AppTextButton(onClick = onClose, modifier = Modifier.weight(1f).height(44.dp)) { Text("取消", color = C.dim) }
        }
    }
}

@Composable
internal fun MovePane(course: Course, week: Int, onDone: (EditOp) -> Unit, onClose: () -> Unit) {
    val span = course.slotSpan.coerceAtLeast(1)
    var day by remember { mutableStateOf(course.dayOfWeek.coerceIn(1, 7)) }
    var start by remember { mutableStateOf(course.startSlot.coerceIn(1, Slots.COUNT)) }
    var all by remember { mutableStateOf(false) }
    val end = (start + span - 1).coerceAtMost(Slots.COUNT)

    PaneShell(onClose) {
        PaneTitle("调整上课时间", onClose)
        Text("${course.name} · ${course.timeText}（共 $span 节）", fontSize = 12.sp, color = C.dim)
        Spacer(Modifier.height(6.dp))
        Text("当前浏览的是第 $week 周", fontSize = 11.5.sp, color = C.warnFg)
        Spacer(Modifier.height(12.dp))
        Text("调到星期", fontSize = 13.sp, color = C.fg)
        Spacer(Modifier.height(6.dp))
        Row {
            (1..7).forEach { d ->
                Chip(WeekUtils.WEEK_LABELS[d - 1].removePrefix("周"), day == d) { day = d }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("开始节次（占用第 $start-$end 节）", fontSize = 13.sp, color = C.fg)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            (1..Slots.COUNT).forEach { s ->
                Chip("$s", start == s, compact = true) { start = s }
            }
        }
        if (start + span - 1 > Slots.COUNT) {
            Spacer(Modifier.height(4.dp))
            Text("注意：会超出第 ${Slots.COUNT} 节，已按最后一节截断。", fontSize = 11.sp, color = C.danger)
        }
        Spacer(Modifier.height(10.dp))
        Text("作用范围", fontSize = 13.sp, color = C.fg)
        Spacer(Modifier.height(6.dp))
        Row {
            Chip(if (all) "只改这一次" else "只改这一次（第 $week 周）", !all) { all = false }
            Chip("本学期此课全部", all) { all = true }
        }
        Spacer(Modifier.height(14.dp))
        AppButton(
            onClick = {
                val s = start.coerceAtMost(Slots.COUNT)
                if (all) {
                    onDone(EditOp(EditKind.MOVE_ALL, course.key, toDay = day, toStart = s))
                } else {
                    onDone(
                        EditOp(
                            EditKind.MOVE_ONCE, course.key, week = week,
                            day = course.dayOfWeek,
                            start = course.startSlot, end = course.endSlot,
                            toDay = day, toStart = s,
                        )
                    )
                }
            },
            colors = appButtonColors(),
            modifier = Modifier.fillMaxWidth().height(44.dp),
        ) { Text(if (all) "整学期都改到 ${WeekUtils.WEEK_LABELS[day - 1]} 第${start}节起" else "把第 $week 周这一次改到 ${WeekUtils.WEEK_LABELS[day - 1]} 第${start}节起") }
    }
}

// ────────────────────────── 常用页面直达 ──────────────────────────

@Composable
internal fun Arrow(text: String, enabled: Boolean, onClick: () -> Unit) {
    if (C.palette.paper) {
        Box(
            Modifier
                .size(30.dp)
                .then(
                    if (enabled) Modifier.border(1.5.dp, C.ink, RoundedCornerShape(1.dp))
                    else Modifier.border(1.5.dp, C.ink.copy(alpha = 0.22f), RoundedCornerShape(1.dp)),
                )
                .clip(RoundedCornerShape(1.dp))
                .clickable(enabled = enabled) { onClick() },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text, style = T.num(14.sp, if (enabled) C.fg else C.ink.copy(alpha = 0.25f)),
                modifier = Modifier.offset(y = (-1).dp),
            )
        }
    } else {
        Text(
            text, fontSize = 18.sp,
            color = if (enabled) C.fg else C.lineStrong,
            modifier = Modifier.clip(RoundedCornerShape(8.dp))
                .clickable(enabled = enabled) { onClick() }
                .padding(horizontal = 10.dp, vertical = 2.dp),
        )
    }
}

@Composable
internal fun AccountPane(
    prefs: Prefs,
    current: String,
    onSwitch: (String) -> Unit,
    onAdd: () -> Unit,
    onClose: () -> Unit,
) {
    val ctx = LocalContext.current
    val saved = mergeAccounts(prefs.accounts, SecretStore.accounts(ctx))
    val cur = if (current.isNotBlank()) current else prefs.username

    PaneShell(onClose) {
        PaneTitle("切换账号", onClose)
        Spacer(Modifier.height(4.dp))
        Text(
            "每个账号的课表缓存和本地修改各存各的，互不影响；成绩与考试按当前登录的账号实时查询。",
            fontSize = 11.5.sp, color = C.dim,
        )
        Spacer(Modifier.height(10.dp))
        if (saved.isEmpty()) {
            Text(
                "还没有记住其他账号。用下面的入口登录一次并勾选「记住密码」，之后就能在这里一键切换。",
                fontSize = 12.5.sp, color = C.dim,
            )
            Spacer(Modifier.height(10.dp))
        } else {
            saved.forEach { id ->
                val isCur = id == cur
                // 校园卡凭据与账号是同一学号，这里只作标注，不参与切换
                val card = CardFee.bound(ctx, id)
                RowItem(
                    if (isCur) "$id（当前）" else id,
                    when {
                        isCur && card -> "已绑定校园卡"
                        isCur -> null
                        card -> "已绑定校园卡 · 点一下切换"
                        else -> "点一下切换到该账号"
                    },
                    onClick = { if (!isCur) onSwitch(id) },
                )
            }
            Spacer(Modifier.height(6.dp))
        }
        RowItem("用其他账号登录", "登录页勾选「记住密码」，下次可一键切换", onClick = onAdd)
        Spacer(Modifier.height(6.dp))
        Text(
            "不想再记住某个账号：登录页账号行右侧的「×」可以单独忘掉它。",
            fontSize = 11.sp, color = C.dim,
        )
    }
}

// ─────────────────────── 校园卡 / 电费 ───────────────────────

private fun two(n: Int) = n.toString().padStart(2, '0')

private fun clockOf(at: Long): String =
    java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.US).format(java.util.Date(at))

/**
 * 电费查询（宿舍剩余电量）。
 *
 * 登录态由 WebView 拿（CardLoginActivity），房间选定后记在本机。
 * 打开面板只显示上一次的结果，不主动联网；要新的就点「立即查询」。
 * 定时查询与余额预警在下面的设置里开，由 CardWatch 每天跑一次。
 */
@Composable
internal fun FeePane(prefs: Prefs, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val sno = prefs.username
    var auth by remember { mutableStateOf(CardFee.load(ctx, sno)) }
    var itemId by remember { mutableStateOf(prefs.cardItemId) }
    var room by remember { mutableStateOf(prefs.cardRoom) }
    var roomName by remember { mutableStateOf(prefs.cardRoomName) }
    var cache by remember { mutableStateOf(CardWatch.decode(prefs.cardCache)) }
    var note by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var tick by remember { mutableStateOf(0) }

    var pickLevel by remember { mutableStateOf(0) }
    var pickCodes by remember { mutableStateOf<List<String>>(emptyList()) }
    var pickOpts by remember { mutableStateOf<List<CardFee.Opt>>(emptyList()) }
    var pickParams by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var pickNames by remember { mutableStateOf<List<String>>(emptyList()) }

    var autoOn by remember { mutableStateOf(prefs.cardAutoOn) }
    var hour by remember { mutableStateOf(prefs.cardHour) }
    var minute by remember { mutableStateOf(prefs.cardMinute) }
    var warnOn by remember { mutableStateOf(prefs.cardWarnOn) }
    var warnText by remember { mutableStateOf(CardWatch.fmtNum(prefs.cardWarn)) }

    var permitted by remember {
        mutableStateOf(NotificationManagerCompat.from(ctx).areNotificationsEnabled())
    }

    val login = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        // 只认本学号的凭据：本机可能还存着别的学号的 token
        if (r.resultCode == Activity.RESULT_OK) auth = CardFee.load(ctx, sno)
    }
    val askPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permitted = granted && NotificationManagerCompat.from(ctx).areNotificationsEnabled()
        note = if (permitted) "通知权限已开启。" else "系统没给通知权限，预警发不出来。"
    }

    fun openLogin() {
        login.launch(
            Intent(ctx, CardLoginActivity::class.java).putExtra(CardLoginActivity.EXTRA_SNO, sno)
        )
    }

    /** 忘记登录：清本机状态并把界面复位。两处按钮共用，省得各写一遍还漏字。 */
    fun forget() {
        CardFee.wipe(ctx, sno)
        auth = null
        cache = null
        itemId = ""
        room = ""
        roomName = ""
        autoOn = false
        warnOn = false
        pickLevel = 0
        pickParams = emptyMap()
        pickNames = emptyList()
        note = "已清除本机保存的校园卡状态。"
    }

    fun saveWarn() {
        val v = warnText.trim().toDoubleOrNull() ?: return
        prefs.cardWarn = v
        warnText = CardWatch.fmtNum(prefs.cardWarn)
    }

    // 费项编号：本机没有才去问一次
    LaunchedEffect(auth?.token) {
        val a = auth ?: return@LaunchedEffect
        if (itemId.isNotBlank()) return@LaunchedEffect
        val r = withContext(Dispatchers.IO) {
            runCatching {
                var cur = a
                if (!cur.alive()) cur = CardFee.refresh(cur) ?: throw CardFee.NeedLogin()
                cur to CardFee.fetchItems(ctx, cur.token)
            }
        }
        r.onSuccess { (cur, list) ->
            if (cur.token != a.token && sno.isNotBlank()) CardFee.save(ctx, sno, cur)
            val hit = list.firstOrNull { it.name.contains("电") } ?: list.firstOrNull()
            itemId = hit?.id.orEmpty()
            if (hit != null) prefs.cardItemId = hit.id   // 定时查询要用
            if (hit == null) note = "这个账号下没有可查的费项。"
        }.onFailure { e ->
            if (e is CardFee.NeedLogin) {
                auth = null
                if (sno.isNotBlank()) CardFee.dropToken(ctx, sno)
                note = "登录已过期，请重新登录。"
            } else {
                note = "查询失败：" + (e.message ?: e.javaClass.simpleName)
            }
        }
    }

    // 选房间：每级拉一次选项
    LaunchedEffect(auth?.token, itemId, room, pickLevel, pickParams) {
        val a = auth ?: return@LaunchedEffect
        if (itemId.isBlank() || room.isNotBlank()) return@LaunchedEffect
        busy = true
        val r = withContext(Dispatchers.IO) {
            runCatching { CardFee.step(ctx, a.token, itemId, pickParams, pickLevel) }
        }
        busy = false
        r.onSuccess { st ->
            if (st.codes.isNotEmpty()) pickCodes = st.codes
            pickOpts = st.opts
            if (st.opts.isEmpty()) note = "这一级没有可选房间。"
        }.onFailure { e -> note = "取房间列表失败：" + (e.message ?: "") }
    }

    // 只有点了「立即查询」或刚选完房间才联网
    LaunchedEffect(tick) {
        if (tick == 0) return@LaunchedEffect
        val a = auth ?: return@LaunchedEffect
        if (itemId.isBlank() || room.isBlank()) return@LaunchedEffect
        busy = true
        note = null
        val picked = CardFee.roomOf(room)
        val r = withContext(Dispatchers.IO) {
            runCatching { CardFee.meters(ctx, a.token, itemId, picked, picked.size) }
        }
        busy = false
        r.onSuccess { a2 ->
            val at = System.currentTimeMillis()
            prefs.cardCache = CardWatch.encode(a2.label, a2.value, a2.unit, at)
            prefs.cardHistory = CardWatch.pushHistory(prefs.cardHistory, a2.used, at)
            cache = CardWatch.decode(prefs.cardCache)
            // 手动查到的数也要立刻反映到桌面小组件，不然得等半小时心跳
            runCatching { HaueWidget.refresh(ctx) }
        }.onFailure { e ->
            if (e is CardFee.NeedLogin) {
                auth = null
                if (sno.isNotBlank()) CardFee.dropToken(ctx, sno)
                note = "登录已过期，请重新登录。"
            } else {
                note = e.message ?: "查询失败"
            }
        }
    }

    // 拨轮拖动时每帧都在变，停下来再落盘和重排
    LaunchedEffect(hour, minute, autoOn) {
        kotlinx.coroutines.delay(500)
        prefs.cardHour = hour
        prefs.cardMinute = minute
        CardWatch.sync(ctx, sno)
    }

    PaneShell(onClose) {
        PaneTitle("电费查询", onClose)
        Text("数据来自学校校园卡平台，只查询，不在这里缴费。", fontSize = 11.5.sp, color = C.dim)
        if (sno.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            // 本机可能存了多个学号，标明这份数据属于谁
            Text("学号 " + sno, fontSize = 11.sp, color = C.dim)
        }
        Spacer(Modifier.height(12.dp))

        if (auth == null) {
            Text(
                "需要先登录一次校园卡。登录页是学校自己的页面，验证码和密码都在那里输入，" +
                    "本应用只保存登录凭据用来查询，不保存密码。",
                fontSize = 12.sp, color = C.fgSub,
            )
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                AppTextButton(
                    onClick = { openLogin() },
                    colors = ButtonDefaults.textButtonColors(contentColor = C.accent),
                ) { Text("登录校园卡") }
            }
            return@PaneShell
        }

        if (room.isBlank()) {
            Text(
                pickNames.joinToString(" ").ifBlank { "依次选择校区、楼栋、楼层、房间" },
                fontSize = 12.sp, color = if (pickNames.isEmpty()) C.dim else C.fgSub,
            )
            Spacer(Modifier.height(10.dp))
            if (busy) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = C.accent)
                    Spacer(Modifier.width(10.dp))
                    Text("正在读取", fontSize = 12.5.sp, color = C.dim)
                }
            } else {
                pickOpts.forEach { o ->
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            val code = pickCodes.getOrNull(pickLevel) ?: return@clickable
                            val next = pickParams + (code to o.value)
                            val names = pickNames + o.name
                            if (pickLevel + 1 < pickCodes.size) {
                                pickParams = next
                                pickNames = names
                                pickLevel += 1
                            } else {
                                val encoded = next.entries.joinToString("&") { it.key + "=" + it.value }
                                prefs.cardRoom = encoded
                                prefs.cardRoomName = names.drop(1).joinToString(" ")
                                room = encoded
                                roomName = prefs.cardRoomName
                                pickParams = emptyMap()
                                pickNames = emptyList()
                                pickLevel = 0
                                tick++          // 选完就查一次
                            }
                        }.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(o.name, fontSize = 13.5.sp, color = C.fg, modifier = Modifier.weight(1f))
                        Text("›", fontSize = 16.sp, color = C.dim)
                    }
                    Box(Modifier.fillMaxWidth().height(0.5.dp).background(C.line))
                }
            }
            note?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, fontSize = 12.sp, color = C.danger)
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                AppTextButton(onClick = { openLogin() }, colors = ButtonDefaults.textButtonColors(contentColor = C.accent)) {
                    Text("重新登录")
                }
                AppTextButton(
                    onClick = { forget() },
                    colors = ButtonDefaults.textButtonColors(contentColor = C.dim),
                ) { Text("忘记登录") }
            }
            return@PaneShell
        }

        // 最近一次结果
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(cache?.label ?: "电费", fontSize = 13.5.sp, color = C.fg, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(2.dp))
                Text(
                    roomName + (cache?.let { " · " + clockOf(it.at) + " 查过" } ?: " · 还没查过"),
                    fontSize = 11.sp, color = C.dim,
                )
                val now = System.currentTimeMillis()
                val use = CardWatch.usage(prefs.cardHistory, now)
                val days = cache?.let { CardWatch.daysLeft(it.value, prefs.cardHistory, now) }
                if (days != null && use != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "够用约 " + days + " 天（近 " + use.days + " 天日均 " +
                            String.format(Locale.US, "%.1f", use.perDay) + " 度）",
                        fontSize = 11.sp, color = C.dim,
                    )
                } else if (cache != null) {
                    // 只有一次读数，日均无从谈起；写清还要等多久，免得以为功能没生效
                    Spacer(Modifier.height(2.dp))
                    Text("够用天数：要两天以上的用电记录", fontSize = 11.sp, color = C.dim)
                }
            }
            cache?.let {
                Text(CardWatch.fmtNum(it.value) + it.unit, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = C.fg)
            }
        }
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(C.line))
        Spacer(Modifier.height(12.dp))

        // 定时查询
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("定时查询", fontSize = 13.5.sp, color = C.fg)
            Spacer(Modifier.weight(1f))
            AppSwitch(
                checked = autoOn,
                onCheckedChange = { on ->
                    autoOn = on
                    prefs.cardAutoOn = on
                    CardWatch.sync(ctx, sno)
                    if (on && !permitted) askPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
                },
            )
        }
        Spacer(Modifier.height(2.dp))
        Text("每天 ${two(hour)}:${two(minute)} 查一次，结果存本地。", fontSize = 11.sp, color = C.dim)
        Spacer(Modifier.height(8.dp))
        TimeWheel(
            hour = hour, minute = minute,
            onHour = { h -> hour = h },
            onMinute = { m -> minute = m },
        )
        if (autoOn) {
            val at = CardWatch.nextAt(hour, minute, System.currentTimeMillis())
            Text("下一次：" + clockOf(at), fontSize = 11.sp, color = C.dim)
        }
        Text(
            "23:00–03:00 学校系统不开放查询，设在这一段的时刻会自动顺延到 03:05。",
            fontSize = 11.sp, color = C.dim,
        )
        Spacer(Modifier.height(12.dp))

        // 余额预警
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("余额预警", fontSize = 13.5.sp, color = C.fg)
            Spacer(Modifier.weight(1f))
            AppSwitch(
                checked = warnOn,
                onCheckedChange = { on ->
                    warnOn = on
                    prefs.cardWarnOn = on
                    if (on) {
                        saveWarn()
                        if (!permitted) askPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("低于", fontSize = 12.5.sp, color = C.fgSub)
            Spacer(Modifier.width(8.dp))
            OutlinedTextField(
                value = warnText,
                onValueChange = { warnText = it.filter { c -> c.isDigit() || c == '.' }.take(6) },
                singleLine = true,
                modifier = Modifier.width(96.dp),
                colors = appFieldColors(),
                textStyle = TextStyle(fontSize = 14.sp, color = C.fg),
            )
            Spacer(Modifier.width(8.dp))
            Text(cache?.unit ?: "度", fontSize = 12.5.sp, color = C.fgSub)
            Spacer(Modifier.width(10.dp))
            Chip("保存", true) { saveWarn(); note = "预警值已保存为 " + warnText }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "每次查到余额都会比对一次；低于这个值时发一条通知（每天最多一条）。",
            fontSize = 11.sp, color = C.dim,
        )
        if (!permitted) {
            Spacer(Modifier.height(6.dp))
            Text("系统未给通知权限，预警发不出来。", fontSize = 11.5.sp, color = C.danger)
            Spacer(Modifier.height(6.dp))
            AppTextButton(
                onClick = { askPerm.launch(Manifest.permission.POST_NOTIFICATIONS) },
                colors = ButtonDefaults.textButtonColors(contentColor = C.accent),
            ) { Text("允许通知权限") }
        }

        if (busy) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = C.accent)
                Spacer(Modifier.width(10.dp))
                Text("正在查询", fontSize = 12.5.sp, color = C.dim)
            }
        }
        note?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, fontSize = 12.sp, color = C.danger)
        }

        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            AppTextButton(onClick = { tick++ }, colors = ButtonDefaults.textButtonColors(contentColor = C.accent)) {
                Text("立即查询")
            }
            AppTextButton(
                onClick = {
                    prefs.cardRoom = ""
                    prefs.cardRoomName = ""
                    room = ""
                    roomName = ""
                    note = null
                    pickLevel = 0
                    pickParams = emptyMap()
                    pickNames = emptyList()
                },
                colors = ButtonDefaults.textButtonColors(contentColor = C.accent),
            ) { Text("换房间") }
            AppTextButton(onClick = { openLogin() }, colors = ButtonDefaults.textButtonColors(contentColor = C.accent)) {
                Text("重新登录")
            }
            AppTextButton(
                onClick = { forget() },
                colors = ButtonDefaults.textButtonColors(contentColor = C.dim),
            ) { Text("忘记登录") }
        }
    }
}
