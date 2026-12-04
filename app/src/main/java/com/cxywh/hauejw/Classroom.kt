package com.cxywh.hauejw

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * 空闲教室：接口是 jwglxt/cdjy/cdjy_cxKxcdlb.html?gnmkdm=N2155。
 *
 * 这页在教务那边是"教室借用"的入口，接口分两步：
 * 参数照官方页面 queryFunc() 抄：xqh_id 校区必填，zcd 周次位掩码，xqj 星期逗号串，jcd 节次位掩码。
 * 少了 xqh_id 服务端就回全量 825 间、完全不过滤，看着像条件失效。
 * 返回是 jqGrid 结构：items 每批最多 10 条，totalCount 才是真实条数。
 */
internal data class Room(
    val id: String,
    val name: String,
    val building: String,
    val floor: String,
    val seats: Int,
    val category: String,
    val campus: String,
    val xqh: String = "",
)

internal object ClassroomApi {
    private const val GN = "N2155"

    /**
     * 每页条数用官方 rowList 里的值（15 / 20 / 30 / 50 / 100）。
     * 传 80 这种列表外的数字，服务端会退化成只回 10 条、totalCount 也只报 10。
     */
    private const val PAGE_ROWS = 1000

    /** 兜底：服务端要是一直回满页，最多翻 20 页就停，别让界面一直转圈。 */
    private const val MAX_PAGES = 20

    private fun url(path: String, query: Boolean) =
        "${JwApi.BASE}/jwglxt/cdjy/$path?doType=${if (query) "query" else "data"}&gnmkdm=$GN"

    /**
     * 节次时段映射成 jcd 位掩码：上午 1-4 节、下午 5-8 节、晚上 9-11 节、全天全选。
     * 位掩码是接口的事，界面上只出现「上午 / 下午 / 晚上 / 全天」这种业务值。
     */
    internal enum class Part(val label: String, val jcd: Int) {
        AM("上午", 0b1111),
        PM("下午", 0b11110000),
        NIGHT("晚上", 0b11100000000),
        ALL("全天", 0b11111111111),
    }

    /** 第 [week] 周（从 1 起）的 zcd 位掩码：第 N 周 = 2^(N-1)。 */
    fun weekMask(week: Int): Int = 1 shl (week.coerceIn(1, 30) - 1)

    /**
     * 拉教室清单。学年学期在教务这边是 xnm（起年）+ xqm（1/2/3 学期）。
     * 实测同一 xnm 下不同 xqm 的教室库可能只有一个是登记过的，所以外层会挨个试。
     *
     * [week] / [day] / [part] 是业务值，zcd / xqj / jcd 三个位掩码在接口层拼好。
     */
    suspend fun rooms(
        xnm: String, xqm: String, name: String, minSeats: String, syr: String,
        week: Int, day: Int, part: Part,
        xqh: String = "1",
    ): List<Room> = withContext(Dispatchers.IO) {
            // 参数照官方页面 queryFunc() 抄：xqh_id 是校区，缺了它服务端就退回全部教室（825 间）不过滤。
        val form = mapOf(
            "zd_fzdm" to "N211205-kxcdlb",
            "xnm" to xnm, "xqm" to xqm,
            "xqh_id" to xqh,
            "jyfs" to "0",
            // syr 是「使用人」过滤：传学号会把结果限制成这个人相关的教室（只剩十来间）。
            // 查空闲教室必须留空，否则换个校区也看不出差别。
            "syr" to "", "syrxm" to "",
            "cdmc" to name, "qszws" to minSeats, "jszws" to "",
            "cdlb_id" to "", "cdejlb_id" to "", "cd_id" to "", "lh" to "", "cdjylx" to "",
            "sfbhkc" to "", "sfkpk" to "", "sfkjy" to "",
            "zcd" to weekMask(week).toString(),
            "xqj" to day.coerceIn(1, 7).toString(),
            "jcd" to part.jcd.toString(),
            "sidx" to "cdbh", "sord" to "asc",
        )
        val referer = "${JwApi.BASE}/jwglxt/cdjy/cdjy_cxKxcdlb.html?gnmkdm=$GN&layout=default"

        val out = LinkedHashMap<String, Room>()
        var page = 1
        while (page <= MAX_PAGES) {
            val body = JwApi.post(
                url("cdjy_cxKxcdlb.html", true),
                form + mapOf("page" to page.toString(), "rows" to PAGE_ROWS.toString()),
                referer = referer, ajax = true,
            )
            val obj = JSONObject(body)
            val arr = obj.optJSONArray("items") ?: break
            if (arr.length() == 0) break
            val before = out.size
            for (i in 0 until arr.length()) {
                val r = parseRoom(arr.getJSONObject(i))
                out.putIfAbsent(r.id + "|" + r.name, r)
            }
            // 服务端不认 page，回的还是同一批：再翻也是白翻，停。
            if (out.size == before) break
            val total = rowTotal(obj)
            if (total > 0 && out.size >= total) break
            // 服务端每页只回 10 条（不认 rows），所以不能用「本页不满就收工」判断翻到底。
            // 只靠 records/total 和「这一页没有新数据」两个信号停。
            page++
        }
        out.values.toList()
    }

    /**
     * 服务端给的总条数，用来判断是否已经拉完。
     * jqGrid 里叫 totalCount（行数）；有的正方接口只给 total，而 total 在 jqGrid 语义下是页数。
     * 所以只有当它明显大于一页时才当成行数，免得把页数当条数提前收工。
     */
    private fun rowTotal(o: JSONObject): Int {
        // 这个接口用的是 jqGrid 的 totalCount（行数），不是 records/total。
        // 之前读错字段，总条数永远取不到，翻到第二页服务器又回同一批，最后只剩 10 间。
        val totalCount = o.optInt("totalCount", -1)
        if (totalCount > 0) return totalCount
        val records = o.optInt("records", -1)
        if (records > 0) return records
        val total = o.optInt("total", -1)
        return if (total > PAGE_ROWS) total else -1
    }

    private fun parseRoom(o: JSONObject) = Room(
        id = o.optString("cd_id"),
        name = o.optString("cdmc"),
        building = o.optString("jxlmc"),
        floor = o.optString("lh"),
        seats = o.optString("zws").toIntOrNull() ?: 0,
        category = o.optString("cdlbmc"),
        campus = o.optString("xqmc"),
        xqh = o.optString("xqh_id"),
    )
}

private val SEAT_FILTERS = listOf("不限" to "", "≥30 座" to "30", "≥60 座" to "60", "≥100 座" to "100")
private val WEEK_DAY = listOf("一", "二", "三", "四", "五", "六", "日")
/** 校区 id 来自官方页面 #xqh_id 的选项：1 西校区 / 2 南校区 / 3 桐柏路 / 4 南阳路。 */
private val CAMPUS = listOf("1" to "西校区", "2" to "南校区", "3" to "桐柏路", "4" to "南阳路")

@Composable
private fun PickChip(label: String, on: Boolean, paper: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.then(
            if (paper) {
                Modifier.border(if (on) 1.6.dp else 1.2.dp, if (on) C.accent else C.ink.copy(alpha = .3f), RoundedCornerShape(1.dp))
                    .background(if (on) C.accentTint else C.card)
            } else Modifier.clip(RoundedCornerShape(8.dp)).background(if (on) C.accentTint else C.card),
        ).clickable { onClick() }.padding(horizontal = 9.dp, vertical = 4.dp),
    ) { Text(label, style = T.body(11.sp, if (on) C.accent else C.fgSub)) }
}

@Composable
internal fun ClassroomPane(prefs: Prefs, term: Term, onClose: () -> Unit) {
    val paper = C.palette.paper
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val xnm = term.xnm.ifBlank { "2026" }
    val xqm = term.xqm.ifBlank { "3" }

    var name by remember { mutableStateOf("") }
    var seat by remember { mutableStateOf(0) }
    var busying by remember { mutableStateOf(false) }
    var rooms by remember { mutableStateOf<List<Room>>(emptyList()) }
    var msg by remember { mutableStateOf("选好周次、星期、节次再点「查询」，列出来的就是这段时间没人用的教室。") }
    // 周次从课表当前周起，星期默认今天，节次默认上午
    var week by remember { mutableIntStateOf(if (term.startDate == null) 1 else ((java.time.temporal.ChronoUnit.DAYS.between(term.startDate, java.time.LocalDate.now()) / 7 + 1).toInt()).coerceIn(1, term.maxWeek.coerceAtLeast(1))) }
    var day by remember { mutableIntStateOf(java.time.LocalDate.now().dayOfWeek.value) }
    var part by remember { mutableStateOf(ClassroomApi.Part.AM) }
    var xqh by remember { mutableStateOf("1") }

    fun load() {
        scope.launch {
            busying = true; msg = ""
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    // 教室库是按学期登记的，先试课表这个学期，空了再退回 3 / 2 / 1
                    val order = listOf(xqm, "3", "2", "1").distinct()
                    // 这个页面不走登录/课表刷新那套流程：withSession 会先把站点地址探实。
                    // 连不上就重探 + 用本机存的密码补登一次再试。
                    JwApi.withSession(ctx) {
                        var got = emptyList<Room>()
                        for (q in order) {
                            got = ClassroomApi.rooms(
                                xnm = xnm, xqm = q, name = name.trim(), minSeats = SEAT_FILTERS[seat].second,
                                syr = "", xqh = xqh, week = week, day = day, part = part,
                            )
                            if (got.isNotEmpty()) break
                        }
                        got
                    }
                }.onFailure { e -> Diag.record("Classroom.load", e) }
            }
            busying = false
            res.fold(
                onSuccess = { list ->
                    rooms = list
                    // 教务这个接口每次只回 10 条：totalCount 才是真实条数，page / pageNumber / rows
                    // 实测全被忽略（传 page=2 仍回第 1 页）。与其假装分页，不如把限制讲清楚。
                    msg = if (list.isEmpty()) "没有查到教室：换个学年学期或去掉筛选条件再试。"
                    else "共 ${list.size} 间空闲教室。这个接口一次最多回 10 间，用教室号或楼号缩小范围能查得更准。"
                },
                onFailure = { e ->
                    rooms = emptyList()
                    // 只给可操作的提示，不回显服务端原文：响应体里可能带会话或账号片段
                    msg = if (e is java.net.ConnectException) "连不上教务系统，检查是否连着校园网，再试一次。"
                    else "查询失败，请稍后重试；如果一直失败，先去课表页登录一次。"
                },
            )
        }
    }

    Box(Modifier.fillMaxSize().background(C.bg)) {
        PaperBackdrop()
        Column(Modifier.fillMaxSize().padding(horizontal = if (paper) 16.dp else 14.dp)) {
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (paper) { SlashMark(5.dp, 16.dp); Spacer(Modifier.width(7.dp)) }
                Text("空闲教室", style = if (paper) T.head(19.sp) else TextStyle(fontSize = 19.sp, fontWeight = FontWeight.Bold, color = C.fg), modifier = Modifier.weight(1f))
                Box(
                    Modifier.then(if (paper) Modifier.border(1.5.dp, C.ink, RoundedCornerShape(1.dp)) else Modifier).clickable { onClose() }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) { Text("关闭", style = T.body(11.5.sp, C.fg)) }
            }
            Spacer(Modifier.height(6.dp))
            InkNote("${term.termName} · 按周次 / 星期 / 节次向教务处查空闲教室，列出来的就是没有排课也没有借用的。")
            Spacer(Modifier.height(10.dp))
            InkField(name, { name = it }, "教室号 / 楼号，可留空")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CAMPUS.forEach { (id, label) -> PickChip(label, id == xqh, paper) { xqh = id } }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("周次", style = T.body(11.5.sp, C.fgSub))
                Spacer(Modifier.width(10.dp))
                Arrow("‹", week > 1) { week -= 1 }
                Spacer(Modifier.width(8.dp))
                Text("第 $week 周", style = T.num(13.sp, C.fg))
                Spacer(Modifier.width(8.dp))
                Arrow("›", week < 20) { week += 1 }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..7).forEach { d -> PickChip(WEEK_DAY[d - 1], d == day, paper) { day = d } }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ClassroomApi.Part.entries.forEach { p -> PickChip(p.label, p == part, paper) { part = p } }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SEAT_FILTERS.forEachIndexed { i, (label, _) ->
                    Box(
                        Modifier.then(
                            if (paper) {
                                Modifier.border(if (i == seat) 1.6.dp else 1.2.dp, if (i == seat) C.accent else C.ink.copy(alpha = .3f), RoundedCornerShape(1.dp))
                                    .background(if (i == seat) C.card else C.card)
                            } else Modifier.clip(RoundedCornerShape(8.dp)).background(if (i == seat) C.accentTint else C.card),
                        ).clickable { seat = i }.padding(horizontal = 9.dp, vertical = 6.dp),
                    ) {
                        Text(label, style = T.body(11.sp, if (i == seat) C.accent else C.fgSub))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            AppButton(onClick = { load() }, enabled = !busying, modifier = Modifier.fillMaxWidth().height(44.dp)) {
                if (busying) {
                    CircularProgressIndicator(color = C.onAccent, strokeWidth = 2.dp, modifier = Modifier.width(16.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text("查询", style = T.body(14.sp, C.onAccent), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            if (msg.isNotBlank()) InkNote(msg)
            Spacer(Modifier.height(4.dp))
            LazyColumn(Modifier.fillMaxWidth()) {
                items(rooms, key = { it.id + it.name }) { r ->
                    Column {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    r.name,
                                    style = if (paper) T.head(14.sp) else TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = C.fg),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    listOf(r.building, r.campus, "${r.seats} 座", r.category).filter { it.isNotBlank() }.joinToString(" · "),
                                    style = T.note(10.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text("空闲", style = T.body(11.sp, C.accent))
                        }
                        if (paper) Box(Modifier.fillMaxWidth().height(1.2.dp).background(C.ink.copy(alpha = 0.16f)))
                    }
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }
}
