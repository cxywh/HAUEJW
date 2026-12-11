package com.cxywh.hauejw

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Create
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ExitToApp
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.List
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 底部导航的四个页签。
 *
 * 原来课表页是「一块画布 + 三个按钮」，成绩/考试/设置都是弹上来的面板。加了导航栏之后
 * 它们各自成为一页，面板只留给"改一个东西就走"的设置项（改课名、换周次、挑主题）。
 */
internal enum class Tab(val label: String) {
    Board("课表"),
    Scores("成绩"),
    Exams("考试"),
    Me("我的"),
}

/**
 * 底部导航栏。
 *
 * 纸墨：顶部一道 2dp 墨线，选中项是一块朱红方块（图标反白），标签跟着变红加粗 —— 参考图里
 * 选中的那一格就是这么标的。经典主题仍是 Material 那种「图标 + 小圆点」的观感。
 */
@Composable
internal fun BottomNav(tab: Tab, week: Int = 1, onPick: (Tab) -> Unit) {
    val paper = C.palette.paper
    val pixel = C.palette.pixel
    Column(Modifier.fillMaxWidth().background(C.card)) {
        if (paper) Box(Modifier.fillMaxWidth().height(2.dp).background(C.ink))
        if (pixel) {
            // 经验条：周次当成等级，左边当前周、右边满 20 周，中间一条绿进度
            val total = 20
            val cur = week.coerceIn(1, total)
            Row(
                Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("$cur", style = T.num(9.5.sp, C.accent))
                Spacer(Modifier.width(5.dp))
                Box(
                    Modifier.weight(1f).height(7.dp)
                        .background(Color(0xFF2B2B2B))
                        .border(1.dp, Color.Black),
                ) {
                    Box(
                        Modifier.fillMaxHeight().fillMaxWidth(cur / total.toFloat())
                            .background(Color(0xFF5EC24A)),
                    )
                }
                Spacer(Modifier.width(5.dp))
                Text("$total", style = T.num(9.5.sp, C.dim))
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = if (paper) 8.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tab.entries.forEach { t ->
                val on = t == tab
                Column(
                    Modifier.weight(1f).clickable { onPick(t) }.padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (pixel) {
                        // 快捷栏：每一格是一个槽位，当前页那格镶白边（和游戏里选中物品一样）
                        Box(
                            Modifier.size(36.dp)
                                .background(if (on) Color(0xFFE8E8E8) else C.card)
                                .border(2.dp, if (on) Color.White else Color.Black)
                                .pixelBevel(inset = !on),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                tabPixelIcon(t),
                                contentDescription = t.label,
                                tint = if (on) C.accent else C.fg,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            t.label,
                            style = TextStyle(fontSize = 10.5.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal),
                            color = if (on) C.accent else C.fgSub,
                        )
                    } else if (S.skin.glyphs) {
                        // 明日香：当前页是一块红色装甲板，图标反白
                        Box(
                            Modifier.size(28.dp)
                                .then(if (on) Modifier.background(C.accent, skinShape(0.dp)) else Modifier),
                            contentAlignment = Alignment.Center,
                        ) {
                            GlyphIcon(
                                tabGlyph(t),
                                tint = if (on) C.onAccent else C.fgSub,
                                accent = if (on) C.onAccent else C.accent,
                                size = 18.dp,
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            t.label,
                            style = TextStyle(fontSize = 10.5.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal),
                            color = if (on) C.accent else C.dim,
                        )
                    } else if (paper) {
                        Box(
                            Modifier.size(26.dp)
                                .then(
                                    if (on) Modifier.background(C.accent, RoundedCornerShape(2.dp))
                                    else Modifier,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                tabIcon(t),
                                contentDescription = t.label,
                                tint = if (on) C.onAccent else C.dim,
                                modifier = Modifier.size(if (on) 17.dp else 19.dp),
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            t.label,
                            style = TextStyle(fontSize = 10.5.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal),
                            color = if (on) C.accent else C.dim,
                        )
                    } else {
                        Icon(
                            tabIcon(t),
                            contentDescription = t.label,
                            tint = if (on) C.accent else C.dim,
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            t.label,
                            fontSize = 10.5.sp,
                            fontWeight = if (on) FontWeight.Medium else FontWeight.Normal,
                            color = if (on) C.accent else C.dim,
                        )
                    }
                }
            }
        }
    }
}

private fun tabIcon(t: Tab): ImageVector = when (t) {
    Tab.Board -> Icons.Outlined.Home
    Tab.Scores -> Icons.Outlined.Star
    Tab.Exams -> Icons.Outlined.Create
    Tab.Me -> Icons.Outlined.Person
}

/** 明日香：控制台模板字图标 */
private fun tabGlyph(t: Tab): Glyph = when (t) {
    Tab.Board -> Glyph.Home
    Tab.Scores -> Glyph.Chart
    Tab.Exams -> Glyph.Doc
    Tab.Me -> Glyph.Person
}

/** 方块皮肤用 12×12 手绘图标，纸墨/经典仍然用 material 线性图标 */
private fun tabPixelIcon(t: Tab): ImageVector = when (t) {
    Tab.Board -> PixelIcons.Home
    Tab.Scores -> PixelIcons.Star
    Tab.Exams -> PixelIcons.Clip
    Tab.Me -> PixelIcons.Person
}

/**
 * 「我的」页：参考图那种资料卡 + 分组列表。
 *
 * 这里只放"进得去的门"，具体设置仍然复用原来的面板，逻辑一行没改；
 * 这样课表页的排版代码不必为了导航改动而重写。
 */
@Composable
internal fun MePage(
    prefs: Prefs,
    tt: Timetable,
    onOpen: (Pane) -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
) {
    val paper = C.palette.paper
    val ctx = LocalContext.current
    val version = remember {
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: ""
    }
    val name = tt.student.name.ifBlank { prefs.username }
    val sub = listOf(tt.student.id.ifBlank { prefs.username }, tt.student.className)
        .filter { it.isNotBlank() }.joinToString(" · ")

    Box(Modifier.fillMaxSize().background(C.bg)) {
        PaperBackdrop()
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = if (paper) 16.dp else 14.dp),
        ) {
            Spacer(Modifier.height(14.dp))
            if (paper) {
                Text("我的", style = T.title(26.sp))
                Spacer(Modifier.height(2.dp))
                Text("ACCOUNT · SETTINGS", style = T.label(9.5.sp, C.dim))
            } else {
                Text("我的", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = C.fg)
            }
            Spacer(Modifier.height(12.dp))

            // 资料卡：头像块 + 名字 + 学号班级 + 三格统计
            InkPanel(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(52.dp)
                                .then(
                                when {
                                    C.palette.pixel -> Modifier.background(C.accent).pixelBevel().border(2.dp, Color.Black)
                                    paper -> Modifier.background(C.accent, skinShape())
                                    else -> Modifier.clip(RoundedCornerShape(14.dp)).background(C.accent)
                                },
                            ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                name.take(1).ifBlank { "学" },
                                style = T.title(26.sp, C.onAccent),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(name, style = if (paper) T.head(17.sp) else TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, color = C.fg), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(2.dp))
                            Text(sub, style = if (paper) T.num(11.sp, C.fgSub) else TextStyle(fontSize = 11.sp, color = C.dim), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (paper) Box(Modifier.fillMaxWidth().height(1.5.dp).background(C.ink.copy(alpha = 0.25f)))
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth()) {
                        StatCell("课程", tt.courses.size.toString(), Modifier.weight(1f))
                        // lastWeek 可能在换设备/换学期后是 0 或负数，这时按学期起始日现算
                        StatCell(
                            "周次",
                            "第 ${run { val w = prefs.lastWeek; if (w > 0) w else WeekUtils.weekOf(tt.term, java.time.LocalDate.now()) }} 周",
                            Modifier.weight(1f),
                        )
                        StatCell("账号", "${prefs.accounts.size}", Modifier.weight(1f))
                    }
                }
            }

            MeGroup("学习") {
                MeRow(MeIcon(Icons.Outlined.Search, PixelIcons.Search, Glyph.Search), "空闲教室", "按周次、星期、节次查空教室") { onOpen(Pane.Classrooms) }
                MeRow(MeIcon(Icons.Outlined.Edit, PixelIcons.Pencil, Glyph.Edit), "本地修改", "改课名、去掉某次课") { onOpen(Pane.Changes) }
            }
            MeGroup("课表") {
                MeRow(MeIcon(Icons.Outlined.Refresh, PixelIcons.Refresh, Glyph.Refresh), "更新课表", "从教务系统重新拉一次") { onRefresh() }
                MeRow(MeIcon(Icons.Outlined.Share, PixelIcons.Share, Glyph.Share), "导入 / 导出", "JSON、CSV、ICS，或导出图片") { onOpen(Pane.Import) }
            }
            MeGroup("生活") {
                MeRow(MeIcon(Icons.Outlined.ShoppingCart, PixelIcons.Bolt, Glyph.Bolt), "电费查询", "宿舍剩余电量、定时查询与预警") { onOpen(Pane.Fee) }
            }
            MeGroup("桌面") {
                MeRow(MeIcon(Icons.Outlined.Home, PixelIcons.Widget, Glyph.Widget), "桌面小组件", "开关、形态、添加到桌面") { onOpen(Pane.Widget) }
                MeRow(MeIcon(Icons.Outlined.Email, PixelIcons.Mail, Glyph.Mail), "回声洞", "底部那句话、编辑内容") { onOpen(Pane.Echo) }
            }
            MeGroup("应用") {
                MeRow(MeIcon(Icons.Outlined.Settings, PixelIcons.Gear, Glyph.Gear), "外观与显示", "纸墨 / 经典、强调色、白天夜晚") { onOpen(Pane.Theme) }
                MeRow(MeIcon(Icons.Outlined.Notifications, PixelIcons.Bell, Glyph.Bell), "课前提醒", "提前多久、怎么提醒") { onOpen(Pane.Remind) }
                MeRow(MeIcon(Icons.Outlined.Menu, PixelIcons.Menu, Glyph.Menu), "菜单顺序", "底部按钮的排列") { onOpen(Pane.Menus) }
                MeRow(MeIcon(Icons.Outlined.Info, PixelIcons.Info, Glyph.Info), "关于", "版本、更新记录、公告与反馈") { onOpen(Pane.About) }
            }
            MeGroup("账户") {
                MeRow(MeIcon(Icons.Outlined.Person, PixelIcons.Person, Glyph.Person), "切换账号", "多个账号各存各的") { onOpen(Pane.Accounts) }
                MeRow(MeIcon(Icons.Outlined.ExitToApp, PixelIcons.Exit, Glyph.Exit), "退出登录", "清掉本机的课表缓存", danger = true) { onLogout() }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                "版本 $version · 河南工程学院教务助手",
                style = if (paper) T.num(9.5.sp, C.dim) else TextStyle(fontSize = 10.sp, color = C.dim),
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
            )
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = T.num(15.sp, C.fg), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        Text(label, style = T.note(10.sp))
    }
}

/** 分组：标题 + 一块墨框面板，行与行之间靠 1.5dp 墨线分隔 */
@Composable
private fun MeGroup(title: String, rows: @Composable ColumnScope.() -> Unit) {
    val paper = C.palette.paper
    Spacer(Modifier.height(16.dp))
    if (paper) InkGroupLabel(title) else Text(title, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = C.dim)
    Spacer(Modifier.height(7.dp))
    InkPanel(Modifier.fillMaxWidth()) {
        Column { rows() }
    }
}

/**
 * 同一行的三种图标：纸墨/经典用 material 线性图标，方块皮肤用 12×12 像素图标，
 * 明日香用控制台模板字图标。
 */
private class MeIcon(val material: ImageVector, val pixel: ImageVector, val glyph: Glyph)

@Composable
private fun MeRow(
    icon: MeIcon,
    title: String,
    sub: String? = null,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val paper = C.palette.paper
    val pixel = C.palette.pixel
    val tint = if (danger) C.danger else C.fg
    Column {
        Row(
            Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(34.dp)
                    .then(
                        if (S.skin.glyphs && paper) {
                            Modifier.border(1.5.dp, tint.copy(alpha = if (danger) 0.6f else 1f), skinShape(0.dp))
                        } else if (paper) {
                            Modifier.border(1.5.dp, tint.copy(alpha = if (danger) 0.6f else 1f), RoundedCornerShape(1.dp))
                        } else {
                            Modifier.clip(RoundedCornerShape(9.dp)).background(if (danger) C.dangerBg else C.accentTint)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (S.skin.glyphs) {
                    GlyphIcon(
                        icon.glyph,
                        tint = tint,
                        accent = if (danger) tint else C.accent,
                        size = 21.dp,
                    )
                } else {
                    Icon(
                        if (pixel) icon.pixel else icon.material, contentDescription = null,
                        tint = if (paper) tint else if (danger) C.danger else C.accent,
                        modifier = Modifier.size(if (pixel) 24.dp else 18.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = if (paper) T.body(14.sp, if (danger) C.danger else C.fg)
                    else TextStyle(fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = if (danger) C.danger else C.fg),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (sub != null) {
                    Spacer(Modifier.height(1.dp))
                    Text(
                        sub,
                        style = if (paper) T.note(10.5.sp) else TextStyle(fontSize = 11.sp, color = C.dim),
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text("›", style = T.head(16.sp, C.dim.copy(alpha = 0.7f)))
        }
        Row(Modifier.fillMaxWidth()) {
            Box(Modifier.width(12.dp).fillMaxHeight())
            Box(
                Modifier.weight(1f).height(if (paper) 1.5.dp else 0.6.dp)
                    .background(if (paper) C.ink.copy(alpha = 0.18f) else C.line),
            )
        }
    }
}
