package com.cxywh.hauejw

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * 原生成绩查询。
 *
 * 为什么要自己做：学校那个成绩页单独打开时脚本链是断的（它假定自己被门户页套着运行），
 * 点「查询」不发请求 —— 探针实测点击命中了按钮（#search_go），但学校自己的 search() 什么都没发。
 * 而接口本身是好的：POST /jwglxt/cjcx/cjcx_cxDgXscj.html?gnmkdm=N305005 + doType=query，
 * 用 App 已登录的会话就能拿到 jqGrid 的 JSON（已在真机上验证出真实成绩数据）。
 * 所以这里直接走接口，不依赖学校页面。
 */
data class ScoreRow(
    val kcmc: String,
    val cj: String,
    val jd: String,
    val kcxzmc: String,
    val jsxm: String,
    val xf: String,
    val kcbj: String,
)

/** 查询结果 + 学校自己给的培养层次（本科 / 专科），用来判断学制是四年还是三年 */
data class ScorePage(val rows: List<ScoreRow>, val pycc: String)

object ScoresApi {

    private const val PAGE = "/jwglxt/cjcx/cjcx_cxDgXscj.html?gnmkdm=N305005"

    /**
     * 查某学年某学期的成绩。xnm 是学年起始年（2023 = 2023-2024），
     * xqm 是正方字典的学期号：3=第一学期, 12=第二学期, 16=第三学期。
     * 会话过期时学校会回登录页 HTML（不是 JSON）→ JSONObject 抛异常，由调用方提示重新登录。
     */
    fun fetch(xnm: Int, xqm: Int): ScorePage {
        val url = JwApi.BASE + PAGE
        val form = mapOf(
            "xnm" to xnm.toString(),
            "xqm" to xqm.toString(),
            "kcbjdm" to "",
            "page" to "1",
            "rows" to "300",
            "sidx" to "",
            "sord" to "asc",
            "_search" to "false",
            "doType" to "query",
        )
        val body = JwApi.post(url, form, referer = url, ajax = true)
        if (body.isBlank()) {
            // 空响应：多半是没带上会话被重定向了，把状态码/最终地址带上便于定位
            throw IllegalStateException("响应为空 · " + JwApi.postDebug(url, form, url))
        }
        val j = JSONObject(body)                       // 非 JSON（登录页）会在这里抛
        val arr = j.optJSONArray("items") ?: return ScorePage(emptyList(), j.optString("pycc"))
        val out = ArrayList<ScoreRow>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            out += ScoreRow(
                kcmc = o.optString("kcmc").ifBlank { o.optString("jxbmc") },
                cj = o.optString("cj").ifBlank { o.optString("bfzcj") },
                jd = o.optString("jd"),
                kcxzmc = o.optString("kcxzmc").ifBlank { o.optString("kclbmc") },
                jsxm = o.optString("jsxm"),
                xf = o.optString("xf"),
                kcbj = o.optString("kcbj"),
            )
        }
        val pycc = if (arr.length() > 0) arr.optJSONObject(0)?.optString("pycc").orEmpty() else ""
        return ScorePage(out, pycc)
    }
}

/** 学期号 → 中文（正方字典） */
internal val TERM_OPTIONS = listOf(3 to "第一学期", 12 to "第二学期", 16 to "第三学期")

internal fun termLabel(code: Int): String =
    TERM_OPTIONS.firstOrNull { it.first == code }?.second ?: "第 ${code} 学期"

/**
 * 学号前四位 = 入学年（如 202300000000 → 2023 年入学）。
 * 学号不是常见格式时返回 null，由调用方回退到当前年推算。
 */
internal fun entryYearOf(ctx: android.content.Context): Int? =
    Prefs(ctx).username.take(4).toIntOrNull()?.takeIf { it in 1990..2100 }

@Composable
fun ScoresPane(onClose: () -> Unit, page: Boolean = false) {
    val paper = C.palette.paper
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    // 学号前四位 = 入学年；据此列出对应学制的学年（四年制本科 / 三年制专科）
    val entry = remember { entryYearOf(ctx) }
    var span by remember { mutableStateOf(4) }
    val years = remember(entry, span) {
        val base = entry ?: (java.time.LocalDate.now().year - 4)
        (base until base + span).toList()
    }
    var year by remember { mutableStateOf(years.first()) }
    var term by remember { mutableStateOf(3) }
    var busy by remember { mutableStateOf(false) }
    var rows by remember { mutableStateOf<List<ScoreRow>?>(null) }
    var msg by remember { mutableStateOf("") }
    // 累计 GPA / 学分进度：要跨全部学年学期逐个拉取（最多 12 次请求），
    // 所以做成用户主动触发并显示进度，不在打开面板时自动跑。
    var cum by remember { mutableStateOf<ScoreSummary?>(null) }
    var cumNote by remember { mutableStateOf("") }
    var cumBusy by remember { mutableStateOf(false) }

    // 切换学制后学年列表变短时，别让选中的年份落在列表外
    LaunchedEffect(years) { if (year !in years) year = years.first() }

    // 学校自己回的培养层次（本科/专科）决定默认学制，用户仍可手动切换
    fun applySpan(pycc: String) {
        when {
            pycc.contains("专科") || pycc.contains("高职") || pycc.contains("中专") -> span = 3
            pycc.isNotBlank() -> span = 4
        }
    }

    fun load() {
        scope.launch {
            busy = true
            msg = ""
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    // 会话过期时学校会回空响应/登录页：重探地址并补登一次再重试（密码不出设备）
                    JwApi.withSession(ctx) { ScoresApi.fetch(year, term) }
                }.onFailure { e -> Diag.record("Scores.load", e) }
            }
            busy = false
            res.fold(
                onSuccess = { page ->
                    rows = page.rows
                    applySpan(page.pycc)
                    // 空结果由下面的内凹提示条统一说明，这里不再重复一句红字
                },
                onFailure = { e ->
                    rows = null
                    msg = "查询失败：${e.message ?: "未知错误"}。" +
                        "如果提示登录相关，请返回主界面重新登录一次。"
                },
            )
        }
    }

    /** 逐个学期拉一遍并累加。进度写在界面上 —— 这个操作要发十几个请求，不能没有反馈。 */
    fun loadCumulative() {
        scope.launch {
            cumBusy = true
            cumNote = ""
            cum = null
            val pairs = years.flatMap { y -> TERM_OPTIONS.map { y to it.first } }
            val acc = mutableListOf<ScoreRow>()
            var emptyTerms = 0
            var failedTerms = 0
            pairs.forEachIndexed { i, (y, code) ->
                cumNote = "读取中 ${i + 1}/${pairs.size}（$y-${y + 1} ${termLabel(code)}）"
                val got = withContext(Dispatchers.IO) {
                    runCatching {
                        JwApi.withSession(ctx) { ScoresApi.fetch(y, code).rows }
                    }.onFailure { e -> Diag.record("Scores.cumulative", e) }.getOrNull()
                }
                when {
                    got == null -> failedTerms++
                    got.isEmpty() -> emptyTerms++
                    else -> acc += got
                }
            }
            cumBusy = false
            val s = summarize(acc)
            cum = s
            cumNote = buildString {
                append("已汇总 ${pairs.size - failedTerms - emptyTerms} 个学期，${s.count} 条成绩")
                if (emptyTerms > 0) append("；$emptyTerms 个学期没有成绩")
                if (failedTerms > 0) append("；$failedTerms 个学期读取失败（可重试）")
            }
        }
    }

    Box(Modifier.fillMaxSize().background(C.bg)) {
    PaperBackdrop()
    Column(
        Modifier.fillMaxSize().padding(14.dp).verticalScroll(rememberScrollState()),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (C.palette.paper) {
                SlashMark(5.dp, 15.dp)
                Spacer(Modifier.width(7.dp))
                Text("我的成绩", style = T.head(18.sp), modifier = Modifier.weight(1f))
                if (!page) {
                    Box(
                        Modifier.border(1.5.dp, C.ink, RoundedCornerShape(1.dp))
                            .clickable { onClose() }.padding(horizontal = 10.dp, vertical = 5.dp),
                    ) { Text("关闭", style = T.body(11.5.sp, C.fg)) }
                    Spacer(Modifier.width(2.dp))
                }
            } else {
                Text("我的成绩", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = C.fg, modifier = Modifier.weight(1f))
                if (!page) Text("关闭", fontSize = 14.sp, color = C.dim, modifier = Modifier.clickable { onClose() })
            }
        }
        Spacer(Modifier.height(4.dp))
        if (C.palette.paper) {
            InkNote("红色 = 不及格，其余按学校规则显示。")
        } else {
            Text(
                "红色 = 不及格，其余按学校规则显示。",
                fontSize = 11.sp, color = C.dim,
            )
        }
        Spacer(Modifier.height(12.dp))

        if (paper) InkGroupLabel("学年")
        else Text("学年", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = C.fg)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            years.forEach { y -> Chip("$y-${y + 1}", y == year) { year = y } }
        }
        Spacer(Modifier.height(10.dp))

        if (paper) InkGroupLabel("学制")
        else Text("学制", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = C.fg)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("四年制", span == 4) { span = 4 }
            Chip("三年制", span == 3) { span = 3 }
        }
        Spacer(Modifier.height(12.dp))

        if (paper) InkGroupLabel("学期")
        else Text("学期", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = C.fg)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TERM_OPTIONS.forEach { (code, label) ->
                Chip(label, code == term) { term = code }
            }
        }
        Spacer(Modifier.height(14.dp))

        if (S.skin.console) {
            QueryConsole("成绩", "门", rows?.size ?: 0, busy, !busy) { load() }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (C.palette.paper) {
                    Box(Modifier.width(118.dp)) {
                        InkButton(if (busy) "查询中…" else "查询", enabled = !busy, loading = busy) { load() }
                    }
                } else {
                Box(
                    Modifier.clip(RoundedCornerShape(10.dp)).background(if (busy) C.dim else C.accent)
                        .clickable(enabled = !busy) { load() }
                        .padding(horizontal = 22.dp, vertical = 11.dp),
                ) {
                    Text(if (busy) "查询中…" else "查询", color = androidx.compose.ui.graphics.Color.White,
                        fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }
                }
                Spacer(Modifier.width(10.dp))
                Text("共 ${rows?.size ?: 0} 门", fontSize = 12.sp, color = C.dim)
            }
        }

        // 查过一次但一条都没有：给个明确的空状态，别让人对着空白页发呆
        if (!busy && rows != null && rows!!.isEmpty()) {
            Spacer(Modifier.height(10.dp))
            InkNote(if (C.palette.pixel) "这个学期还没有成绩记录" else "这个学期还没有成绩记录，换个学期再试")
        }

        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .then(
                    if (C.palette.paper) Modifier.border(1.5.dp, C.ink, RoundedCornerShape(1.dp))
                    else Modifier.clip(RoundedCornerShape(10.dp)).background(if (cumBusy) C.dim else C.accentTint),
                )
                .then(if (C.palette.paper) Modifier.background(C.card) else Modifier)
                .clickable(enabled = !cumBusy) { if (!cumBusy) loadCumulative() }
                .padding(horizontal = 18.dp, vertical = 10.dp),
        ) {
            Text(
                if (cumBusy) "汇总中…" else "累计全部学期（GPA / 学分）",
                color = if (cumBusy && !C.palette.paper) C.onAccent else C.fg,
                fontSize = 13.sp, fontWeight = FontWeight.Medium,
            )
        }
        if (cumNote.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(cumNote, fontSize = 12.sp, color = C.dim)
        }
        cum?.let { s ->
            // 一门成绩都没汇总到时不画这张卡：0 门的 GPA 卡只有「—」和一串 0，看不出信息
            if (s.count > 0) {
                Spacer(Modifier.height(12.dp))
                ScoreSummaryCard(title = "全部学期累计", sum = s)
            }
        }

        if (msg.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(msg, fontSize = 12.sp, color = C.danger)
        }

        rows?.let { list ->
            val sum = summarize(list)
            if (sum.count > 0) {
                Spacer(Modifier.height(12.dp))
                ScoreSummaryCard(title = "$year-${year + 1} 年 ${termLabel(term)}", sum = sum)
            }
            Spacer(Modifier.height(12.dp))
            list.forEachIndexed { i, r ->
                ScoreCard(r, paper, Modifier.appear(i))
                Spacer(Modifier.height(8.dp))
            }
        }
        Spacer(Modifier.height(20.dp))
    }
    }
}

/**
 * 成绩汇总卡：加权 GPA + 学分进度 + 分类小计。
 * 只呈现算出来的数，并写明口径 —— 学校算法各校不同，这里不替它下结论。
 */
@Composable
internal fun ScoreSummaryCard(title: String, sum: ScoreSummary) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(if (C.palette.paper) 1.dp else 12.dp)).background(C.card)
            .then(if (C.palette.paper) Modifier.border(1.5.dp, C.ink, RoundedCornerShape(1.dp)) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        if (C.palette.paper) {
            Text(
                title,
                style = androidx.compose.ui.text.TextStyle(
                    fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    color = C.fgSub, letterSpacing = 1.1.sp,
                ),
            )
        } else {
            Text(title, fontSize = 12.sp, color = C.dim)
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                if (sum.gpa != null) fmt2(sum.gpa) else "—",
                fontSize = 30.sp, fontWeight = FontWeight.Bold, color = C.accent,
            )
            Spacer(Modifier.width(8.dp))
            Text("加权 GPA", fontSize = 12.sp, color = C.fgSub,
                modifier = Modifier.padding(bottom = 6.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "共 ${sum.count} 门 · 学分 ${fmtCredit(sum.credits)} · 通过学分 ${fmtCredit(sum.passedCredits)}" +
                if (sum.failedCount > 0) " · 不及格 ${sum.failedCount} 门" else "",
            fontSize = 12.sp, color = if (sum.failedCount > 0) C.danger else C.fgSub,
        )
        // 方块皮肤的像素字行高只有 1em，这两行中间不垫一点空隙会贴在一起
        if (C.palette.pixel) Spacer(Modifier.height(4.dp))
        Text("加权平均分 ${fmt2(sum.avg)}", fontSize = 12.sp, color = C.fgSub)
        if (sum.byCategory.size > 1) {
            Spacer(Modifier.height(8.dp))
            sum.byCategory.forEach { c ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Text(c.name, fontSize = 11.sp, color = C.fgSub, modifier = Modifier.weight(1f))
                    Text(
                        "${c.count} 门 · ${fmtCredit(c.credits)} 学分 · GPA ${fmt2(c.gpa)}",
                        fontSize = 11.sp, color = C.dim,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "口径：绩点与学分按学校返回的数据直接加权，不是估算；学校没给绩点的课程（多为等级制）只计学分、不进 GPA。",
            fontSize = 10.sp, color = C.dim,
        )
    }
}

/**
 * 单门成绩：课程名 + 分数，下面一行是学校给的课程性质 / 学分 / 绩点 / 教师。
 * 从列表里抽出来，是为了让列表本身只剩「遍历 + 间距」，加装饰（边框、发光）时不必动循环。
 *
 * 方块皮肤给这一行挂了两件东西：
 *  - 90 分及以上算「附魔」：紫边 + 由外向内三层递减的紫光，像游戏里刷了附魔的装备
 *  - 不及格算「红石」：红边压住整行，配上本来就红的分数
 * 纸墨与经典主题只保留原来的卡片，一个像素都不加。
 */
@Composable
internal fun ScoreCard(r: ScoreRow, paper: Boolean, modifier: Modifier = Modifier) {
    val pixel = C.palette.pixel
    val n = r.cj.toDoubleOrNull()
    val fail = n != null && n < 60
    val enchanted = pixel && n != null && n >= 90
    val shape = if (paper) skinShape(1.dp) else RoundedCornerShape(10.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(C.card)
            .then(if (paper) Modifier.border(1.5.dp, C.ink, shape) else Modifier)
            .then(if (enchanted) Modifier.enchantGlow(10.dp) else Modifier)
            .then(if (pixel && fail) Modifier.border(2.dp, REDSTONE, shape) else Modifier)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(r.kcmc.ifBlank { "（未命名课程）" }, fontSize = 15.sp,
                fontWeight = FontWeight.Medium, color = C.fg, modifier = Modifier.weight(1f))
            Text(r.cj, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                color = if (fail) C.danger else C.pass)
        }
        Spacer(Modifier.height(3.dp))
        Text(
            buildString {
                if (r.kcxzmc.isNotBlank()) append(r.kcxzmc)
                if (r.xf.isNotBlank() && r.xf != "0") { if (isNotEmpty()) append(" · "); append("${r.xf} 学分") }
                if (r.jd.isNotBlank() && r.jd != "0") { if (isNotEmpty()) append(" · "); append("绩点 ${r.jd}") }
                if (r.jsxm.isNotBlank()) { if (isNotEmpty()) append(" · "); append(r.jsxm) }
                if (r.kcbj.isNotBlank() && r.kcbj != "主修") { if (isNotEmpty()) append(" · "); append(r.kcbj) }
            },
            fontSize = 11.sp, color = C.dim,
        )
    }
}

/** 附魔紫与红石红。取自游戏里附魔光效和红石火把的色相，方块主题专用 */
private val ENCHANT = Color(0xFFA86BE0)
private val REDSTONE = Color(0xFFB33A2E)

/**
 * 附魔光：最外 2dp 是紫边，再往里叠两层越来越淡的紫圈。
 * 方块主题本来就不用模糊，硬边渐层反而更像像素画里的「发光」。
 */
private fun Modifier.enchantGlow(radius: Dp): Modifier = drawBehind {
    val cr = CornerRadius(radius.toPx())
    val layers = listOf(
        Triple(0.dp.toPx(), 2.dp.toPx(), ENCHANT.copy(alpha = 0.95f)),
        Triple(2.dp.toPx(), 1.dp.toPx(), ENCHANT.copy(alpha = 0.34f)),
        Triple(3.5f.dp.toPx(), 1.dp.toPx(), ENCHANT.copy(alpha = 0.15f)),
    )
    layers.forEach { (inset, w, col) ->
        val half = inset + w / 2f
        drawRoundRect(
            color = col,
            topLeft = Offset(half, half),
            size = Size(size.width - half * 2, size.height - half * 2),
            cornerRadius = cr,
            style = Stroke(width = w),
        )
    }
}

@Composable
internal fun Chip(label: String, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(if (C.palette.paper) 1.dp else 20.dp))
            .background(if (on) C.accent else C.card)
            .then(
                if (C.palette.paper && !on) Modifier.border(1.2.dp, C.ink.copy(alpha = 0.30f), RoundedCornerShape(1.dp))
                else Modifier
            )
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 7.dp),
    ) {
        Text(
            label, fontSize = 12.sp,
            color = if (on) C.onAccent else C.fg,
            fontWeight = if (C.palette.paper) FontWeight.Medium else FontWeight.Normal,
        )
    }
}
