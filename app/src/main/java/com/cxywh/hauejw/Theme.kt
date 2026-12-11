package com.cxywh.hauejw

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 一套配色。四个主题共用同一批字段名，界面代码只认字段名，换主题不用改界面。 */
data class Palette(
    val id: String, val title: String, val desc: String,
    val dark: Boolean = false, val glass: Boolean = false,
    val bg: Color, val card: Color, val cardBorder: Color,
    val fg: Color, val fgSub: Color, val dim: Color,
    val line: Color, val lineStrong: Color,
    val accent: Color, val accentTint: Color,
    val selBg: Color, val todayBg: Color,
    val warnBg: Color, val warnFg: Color,
    val okBg: Color, val okFg: Color,
    val danger: Color, val dangerBg: Color,
    /** 「中」分割线（4、5 节之间） */
    val noon: Color,
    /** 「晚」分割线（8、9 节之间） */
    val night: Color,
    /** 玻璃主题的背景光斑 */
    val backdrop: List<Color> = emptyList(),
    val blur: Dp = 0.dp,
    /**
     * 皮肤种类。之前只有 `paper: Boolean`，加到第三种（方块）就装不下了，
     * 改成枚举；[paper] 保留成派生属性，老的 `if (paper)` 判断一行都不用改。
     */
    val skin: SkinKind = SkinKind.PLAIN,
    /** 描边与硬阴影的颜色。纸墨主题下是墨色，其他主题不用这个字段 */
    val ink: Color = fg,
    /** 纸纹点阵的颜色，纸墨主题下才有 */
    val dot: Color = Color.Transparent,
    /**
     * 「及格/通过」这类语义色。默认跟主色走（分数原来就是刷主色），
     * 但主色本身是红的时候（明日香）得单独给一个，否则和「红色 = 不及格」打架。
     */
    val pass: Color = accent,
) {
    /**
     * 「有框」皮肤：墨线描边、直角、硬阴影那一套。
     *
     * 这两个布尔是**能力位**，不是皮肤身份：读的是 [SkinKind.geometry] 里的
     * `framed` / `blocky`，所以以后新加一套「有框但不是方块」的皮肤（比如蓝图、
     * 手绘），界面里这些 `if (paper)` 会自动走硬边路线，不用改一屏一屏的代码。
     */
    val paper: Boolean get() = skin.geometry.framed

    /** 方块皮肤：额外的倒角、槽位、实色方块 */
    val pixel: Boolean get() = skin.geometry.blocky

    /**
     * 主色上的字。按主色亮度选白字或墨字，而不是只看深浅主题——
     * 强调色是可以换的，换成赭黄底再配白字就糊了。
     * 放在 Palette 上而不是 C 上，是因为外观面板的缩略图要按「预览那张主题」算，
     * 不能按当前正在用的那张算。
     */
    val onAccent: Color
        get() {
            val a = accent
            val lum = 0.2126f * a.red + 0.7152f * a.green + 0.0722f * a.blue
            val darkInk = Color(0xFF14110C)
            return when {
                dark -> if (lum > 0.5f) darkInk else Color.White
                lum > 0.62f -> darkInk
                else -> Color.White
            }
        }
}

/**
 * 一套皮肤的**身份**：名字、预览用的文案、白天/夜晚两张主题的 id、几何参数、排版。
 *
 * 加一套新皮肤 = 在这里加一个枚举项 + 两张 [Palette] + 在 Ink.kt 里实现它的画法；
 * 加一张新的**配色**（皮肤不变）= 只加一条 [Palette]，把 id 填进对应枚举项的
 * `dayId` / `nightId` 即可，界面代码一行都不用动。
 */
enum class SkinKind(
    val title: String,
    /** 外观面板上的英文小标 */
    val en: String,
    val blurb: String,
    val dayId: String,
    val nightId: String,
    val geometry: Skin,
    val typo: TypeScale,
) {
    PAPER("纸墨", "MANGA", "米色纸面、墨线描边，像印在纸上", "ink", "ink-night", Skins.paper, TypeScales.paper),
    PIXEL("方块", "PIXEL", "石头 GUI、倒角槽位、像素字", "mc", "mc-night", Skins.pixel, TypeScales.pixel),
    PLAIN("经典", "CLASSIC", "原来的圆角卡片，最中性", "light", "dark", Skins.plain, TypeScales.plain),
    ASUKA("明日香", "ASUKA", "二号机红、驾驶舱黑，读数像 NERV 终端", "asuka", "asuka-night", Skins.asuka, TypeScales.asuka),
}

object Palettes {

    val light = Palette(
        id = "light", title = "亮色", desc = "白底分层灰，白天看最清楚",
        bg = Color(0xFFEFF2F7), card = Color(0xFFFCFDFF), cardBorder = Color(0x00000000),
        fg = Color(0xFF16191F), fgSub = Color(0xFF5C6675), dim = Color(0xFF9AA3B2),
        line = Color(0xFFF2F4F9), lineStrong = Color(0xFFE6EAF2),
        accent = Color(0xFF4F46E5), accentTint = Color(0xFFE7EAFE),
        selBg = Color(0xFFF7F9FE), todayBg = Color(0xFFEEF1FE),
        warnBg = Color(0xFFFFF6E5), warnFg = Color(0xFF96600A),
        okBg = Color(0xFFE8F7EE), okFg = Color(0xFF1B7F4B),
        danger = Color(0xFFD93F3F), dangerBg = Color(0xFFFDEEEE),
        noon = Color(0xFFD98A1F), night = Color(0xFF4F46E5),
    )

    val dark = Palette(
        id = "dark", title = "暗色", desc = "深色分层，卡片浮起来", dark = true,
        bg = Color(0xFF0E1015), card = Color(0xFF171A21), cardBorder = Color(0x1FFFFFFF),
        fg = Color(0xFFEFF1F6), fgSub = Color(0xFFB4BECD), dim = Color(0xFF8C96A6),
        line = Color(0xFF1F232C), lineStrong = Color(0xFF2A3040),
        accent = Color(0xFF8B95FF), accentTint = Color(0xFF232842),
        selBg = Color(0xFF1A1E26), todayBg = Color(0xFF1E2445),
        warnBg = Color(0xFF3A2E14), warnFg = Color(0xFFF0C46E),
        okBg = Color(0xFF14301F), okFg = Color(0xFF6FDC9B),
        danger = Color(0xFFEF6B6B), dangerBg = Color(0xFF3A1D1D),
        noon = Color(0xFFE8A34A), night = Color(0xFF8C9CFF),
    )

    // 纸墨两张皮肤。颜色是从参考图里逐点取的，别再手改十六进制：
    // 纸底 #F3ECDC / 卡面 #F9F5E9 / 墨 #1C150D / 朱红 #D8232E
    val ink = Palette(
        id = "ink", title = "纸墨", desc = "米色纸面、墨线硬边，像印在纸上的一张课表", skin = SkinKind.PAPER,
        bg = Color(0xFFF3ECDC), card = Color(0xFFF9F5E9), cardBorder = Color(0xFF1C150D),
        fg = Color(0xFF1C150D), fgSub = Color(0xFF6B6250), dim = Color(0xFF958B76),
        line = Color(0xFFE2D9C2), lineStrong = Color(0xFF1C150D),
        accent = Color(0xFFD8232E), accentTint = Color(0xFFF6DDD9),
        selBg = Color(0xFFFBF4E2), todayBg = Color(0xFFF5E5C7),
        warnBg = Color(0xFFF6E6C4), warnFg = Color(0xFF7A4A06),
        okBg = Color(0xFFDCEAD2), okFg = Color(0xFF2E5B2A),
        danger = Color(0xFFB3261E), dangerBg = Color(0xFFF5DAD6),
        noon = Color(0xFFDCA83B), night = Color(0xFF1D4CD6),
        ink = Color(0xFF1C150D), dot = Color(0xFFD6CCB1),
    )

    val inkNight = Palette(
        id = "ink-night", title = "纸墨·夜", desc = "炭黑纸面，朱红记号照旧", dark = true, skin = SkinKind.PAPER,
        bg = Color(0xFF15120E), card = Color(0xFF1F1B15), cardBorder = Color(0xFFEDE3CC),
        fg = Color(0xFFF2E9D4), fgSub = Color(0xFFB0A68D), dim = Color(0xFF857C69),
        line = Color(0xFF322C22), lineStrong = Color(0xFFEDE3CC),
        accent = Color(0xFFE4434A), accentTint = Color(0xFF3A1E1C),
        selBg = Color(0xFF241F18), todayBg = Color(0xFF2E2517),
        warnBg = Color(0xFF3A2E14), warnFg = Color(0xFFF0C46E),
        okBg = Color(0xFF1D3020), okFg = Color(0xFF8FD3A2),
        danger = Color(0xFFF27C74), dangerBg = Color(0xFF3A1D1A),
        noon = Color(0xFFE0B25A), night = Color(0xFF8FA6FF),
        ink = Color(0xFFEDE3CC), dot = Color(0xFF2B251C),
    )

    // 方块（Minecraft GUI）：石头面板 + 黑边 + 倒角，课表格子就是槽位。
    // 颜色直接取游戏里的材质色：石头 #C6C6C6 / 槽位底 #8B8B8B / GUI 文字 #3F3F3F
    val mc = Palette(
        id = "mc", title = "方块", desc = "石头面板、像素滑块，草地方块在顶上", skin = SkinKind.PIXEL,
        bg = Color(0xFFADADAD), card = Color(0xFFC6C6C6), cardBorder = Color(0xFF000000),
        fg = Color(0xFF3F3F3F), fgSub = Color(0xFF5A5A5A), dim = Color(0xFF7E7E7E),
        line = Color(0xFFB4B4B4), lineStrong = Color(0xFF555555),
        accent = Color(0xFF3C8527), accentTint = Color(0xFF9CC27F),
        selBg = Color(0xFFBEBEBE), todayBg = Color(0xFFE0C15A),
        warnBg = Color(0xFFE8CF7A), warnFg = Color(0xFF4A3500),
        okBg = Color(0xFFB9D9A6), okFg = Color(0xFF1E4A12),
        danger = Color(0xFFA32B2B), dangerBg = Color(0xFFE3B9B7),
        noon = Color(0xFFC08A0E), night = Color(0xFF2E4BA8),
        ink = Color(0xFF000000), dot = Color(0xFFBBBBBB),
    )

    // 方块·夜：深板岩底（#2B2B2B），槽位更暗，边框仍是纯黑，倒角用灰白
    val mcNight = Palette(
        id = "mc-night", title = "方块·夜", desc = "深板岩底、火把黄字", dark = true, skin = SkinKind.PIXEL,
        bg = Color(0xFF141414), card = Color(0xFF313131), cardBorder = Color(0xFF000000),
        fg = Color(0xFFE6E6E6), fgSub = Color(0xFFB4B4B4), dim = Color(0xFF8A8A8A),
        line = Color(0xFF3E3E3E), lineStrong = Color(0xFF6E6E6E),
        accent = Color(0xFF6BC24A), accentTint = Color(0xFF2C4A22),
        selBg = Color(0xFF3A3A3A), todayBg = Color(0xFF4A3F1C),
        warnBg = Color(0xFF463A15), warnFg = Color(0xFFF0C46E),
        okBg = Color(0xFF20351B), okFg = Color(0xFF9FDC84),
        danger = Color(0xFFE0625C), dangerBg = Color(0xFF43201E),
        noon = Color(0xFFE0B25A), night = Color(0xFF7C93E8),
        ink = Color(0xFF000000), dot = Color(0xFF2A2A2A),
    )

    // 明日香 / EVA-02。取色：二号机机体红 #D6102F、插入栓琥珀 #F0A030、
    // NERV 黑 #0A090B。白天是"机库灯下的白"，夜里把描边直接换成红框——
    // 红框就是这张主题最一眼认得出的地方。
    val asuka = Palette(
        id = "asuka", title = "明日香", desc = "二号机红、机库白，像驾驶舱界面", skin = SkinKind.ASUKA,
        bg = Color(0xFFF2EEEE), card = Color(0xFFFFFDFD), cardBorder = Color(0xFF1B1113),
        fg = Color(0xFF1B1113), fgSub = Color(0xFF5F4B4D), dim = Color(0xFF9B8683),
        line = Color(0xFFE7DFE0), lineStrong = Color(0xFF1B1113),
        accent = Color(0xFFD6102F), accentTint = Color(0xFFF9DDE0),
        selBg = Color(0xFFFDF0F0), todayBg = Color(0xFFF9DFC0),
        warnBg = Color(0xFFFBE9BE), warnFg = Color(0xFF7A4A06),
        okBg = Color(0xFFD9EBDE), okFg = Color(0xFF1F5B3B),
        danger = Color(0xFFC1121F), dangerBg = Color(0xFFF8D9D9),
        noon = Color(0xFFDE7A12), night = Color(0xFF8E1B33),
        ink = Color(0xFF1B1113), dot = Color(0xFFE5DEDF), pass = Color(0xFF12734A),
    )

    val asukaNight = Palette(
        id = "asuka-night", title = "明日香·夜", desc = "驾驶舱黑底，红框读数", dark = true, skin = SkinKind.ASUKA,
        bg = Color(0xFF0A090B), card = Color(0xFF171316), cardBorder = Color(0xFFFF3B4E),
        fg = Color(0xFFF2E8E4), fgSub = Color(0xFFC0ADA8), dim = Color(0xFF8B7A76),
        line = Color(0xFF2C2228), lineStrong = Color(0xFFFF3B4E),
        accent = Color(0xFFFF3B4E), accentTint = Color(0xFF3B1219),
        selBg = Color(0xFF241A1F), todayBg = Color(0xFF3C2A12),
        warnBg = Color(0xFF3E2C10), warnFg = Color(0xFFF5C46A),
        okBg = Color(0xFF17301F), okFg = Color(0xFF74DB9C),
        danger = Color(0xFFFF7A46), dangerBg = Color(0xFF3D1A12),
        noon = Color(0xFFF0A030), night = Color(0xFFFF4A5C),
        ink = Color(0xFFFF3B4E), dot = Color(0xFF2A1A20), pass = Color(0xFF4FE08C),
    )

    val all = listOf(ink, inkNight, mc, mcNight, light, dark, asuka, asukaNight)
}

/**
 * 主题目录。界面只从这里取主题 id，别再散着写 "ink" / "mc-night" 这种字符串——
 * 以前外观面板里就是三张卡各自 `if (night)` 拼 id，加第四套皮肤得改 UI 代码。
 */
object Themes {
    /** 每套皮肤的白天主题 */
    fun day(kind: SkinKind): Palette = C.byId(kind.dayId)

    /** 每套皮肤的夜晚主题 */
    fun night(kind: SkinKind): Palette = C.byId(kind.nightId)

    fun of(kind: SkinKind, night: Boolean): Palette = if (night) night(kind) else day(kind)

    /** 外观面板切白天/夜晚时用：只换 id，不动几何 */
    fun idOf(kind: SkinKind, night: Boolean): String = if (night) kind.nightId else kind.dayId

    val kinds: List<SkinKind> get() = SkinKind.entries

    /** id 是否注册过。存档里留着旧主题名时用它挡一下 */
    fun exists(id: String): Boolean = Palettes.all.any { it.id == id }

    /** 所有已注册的主题，按皮肤分组、组内白天在前 */
    val all: List<Palette> get() = kinds.flatMap { listOf(day(it), night(it)) }
}

/**
 * 全局当前配色。getter 读的是 Compose 的 MutableState，
 * 所以界面里任何 `C.xxx` 都会在换主题时自动重组，不用到处传参。
 */
object C {
    private var state by mutableStateOf(Palettes.ink)

    var palette: Palette
        get() = state
        set(v) { state = v }

    fun byId(id: String): Palette = Palettes.all.firstOrNull { it.id == id } ?: Palettes.ink

    /**
     * 换主题的唯一入口。强调色为 null 时用皮肤自带的那个；
     * 传了色就换掉，并把选中底色跟着调和，免得红底配紫选中块。
     */
    fun setTheme(id: String, accent: Color? = null) {
        state = byId(id).let { p ->
            if (accent == null) p else p.copy(
                accent = accent,
                accentTint = lerp(p.card, accent, if (p.dark) 0.28f else 0.18f),
            )
        }
    }

    val bg get() = state.bg
    val card get() = state.card
    val cardBorder get() = state.cardBorder
    val fg get() = state.fg
    val fgSub get() = state.fgSub
    val dim get() = state.dim
    val line get() = state.line
    val lineStrong get() = state.lineStrong
    val ink get() = state.ink
    val dot get() = state.dot
    val pass get() = state.pass
    val accent get() = state.accent
    val accentTint get() = state.accentTint
    val primary get() = state.accent
    val selBg get() = state.selBg
    val todayBg get() = state.todayBg
    val warnBg get() = state.warnBg
    val warnFg get() = state.warnFg
    val okBg get() = state.okBg
    val okFg get() = state.okFg
    val danger get() = state.danger
    val dangerBg get() = state.dangerBg
    val noon get() = state.noon
    val night get() = state.night

    /**
     * 硬阴影的颜色。白天是墨色（印刷错版那种实心块）；
     * 夜里必须换成更深的黑——拿米白去当阴影会在暗底上变成发光的反色块，看着像渲染错误。
     */
    val shadow: Color
        get() = if (state.dark) Color(0xFF07060A) else state.ink

    /**
     * 主色上的字。逻辑在 [Palette.onAccent] 里，这里只是转一下当前主题的。
     */
    val onAccent: Color get() = state.onAccent

    /**
     * 页面底色。玻璃主题下要透明——否则整页的不透明底色会把背景光斑盖掉
     * （踩过：光斑画了、层级也对，就是看不见，因为被页面自己铺的底色盖住了）。
     */
    val screenBg get() = if (state.glass) Color.Transparent else state.bg

    // 兼容旧调用
    val todayCell get() = state.todayBg
    val yellow get() = Color(0xFFFFC400)
    val yellowSoft get() = Color(0xFFFFF3C4)
}

/**
 * 按课程名稳定取色。
 * bar 左侧色条 / fill 卡片底 / ink 卡片上的字。
 * 暗色与玻璃主题下卡片改成半透明深色、字用浅色，保证对比度。
 */
object CourseColors {
    /** bar 色条起点（终点由它加深得来）; from/to 卡片渐变两端; ink 卡上文字 */
    data class Tone(val bar: Color, val from: Color, val to: Color, val ink: Color)

    private val palette = listOf(
        Tone(Color(0xFF4F46E5), Color(0xFFF1F3FE), Color(0xFFE4E8FD), Color(0xFF2E2A7A)),
        Tone(Color(0xFF0F766E), Color(0xFFEDF8F6), Color(0xFFDDF0EC), Color(0xFF11554E)),
        Tone(Color(0xFFB45309), Color(0xFFFDF6EC), Color(0xFFFBEBD6), Color(0xFF7A3A06)),
        Tone(Color(0xFFBE123C), Color(0xFFFDF2F6), Color(0xFFFBE3EC), Color(0xFF831843)),
        Tone(Color(0xFF7E22CE), Color(0xFFF7F0FE), Color(0xFFEFE2FB), Color(0xFF4C1D95)),
        Tone(Color(0xFF15803D), Color(0xFFEDF8F0), Color(0xFFDDF0E4), Color(0xFF14532D)),
        Tone(Color(0xFF1D4ED8), Color(0xFFEEF3FE), Color(0xFFE1EAFD), Color(0xFF1E3A8A)),
        Tone(Color(0xFF0E7490), Color(0xFFEDF7FA), Color(0xFFDEF0F6), Color(0xFF164E63)),
    )

    private fun idx(name: String): Int {
        var h = 0
        for (ch in name) h = (h * 31 + ch.code) and 0x7FFFFFFF
        return h % palette.size
    }

    private fun tone(name: String): Tone = palette[idx(name)]

    /** 左侧色条的渐变两端：亮色主题加深、暗色主题提亮，做出立体感而不是一块死色块 */
    fun barColors(name: String): Pair<Color, Color> {
        val b = tone(name).bar
        // 纸墨/方块都是硬边，色条不许有渐变，一块实色
        if (C.palette.paper) return b to b
        return if (C.palette.dark) b to lerp(b, Color.White, 0.28f)
        else b to lerp(b, Color.Black, 0.22f)
    }

    /** 卡片渐变两端。亮色=极浅低饱和同色相；暗色/玻璃=同色相半透明深色 */
    fun fillColors(name: String): Pair<Color, Color> {
        val t = tone(name)
        if (C.palette.pixel) {
            // 方块：课程就是一整块羊毛/染色方块，上边提亮下边压暗，只给 10% 的幅度，
            // 多了会像渐变按钮，少了就是一块死色
            val top = lerp(t.bar, Color.White, 0.16f)
            val bottom = lerp(t.bar, Color.Black, 0.14f)
            return top to bottom
        }
        if (C.palette.paper) {
            // 纸墨：卡片就是一张纸，靠墨线描边和左侧色条区分课程，底色只留极淡的色相
            return if (C.palette.dark) {
                lerp(C.palette.card, t.bar, 0.20f) to lerp(C.palette.card, t.bar, 0.28f)
            } else {
                Color(0xFFFFFCF2) to lerp(Color(0xFFFFFCF2), t.bar, 0.10f)
            }
        }
        return if (C.palette.dark) {
            // 暗色下卡片是同色相半透明深色渐变：太淡看不见、太浓会盖掉深色底，
            // 0.40→0.52 是深色 card(#171A21) 上能看出渐变又不刺眼的区间
            lerp(t.bar, Color.Black, 0.28f).copy(alpha = 0.48f) to
                lerp(t.bar, Color.Black, 0.58f).copy(alpha = 0.60f)
        } else {
            t.from to t.to
        }
    }

    /** 左侧色条 */
    fun bar(name: String): Color = tone(name).bar

    /** 卡片主色（渐变中值），给不支持渐变的地方兜底 */
    fun fill(name: String): Color = fillColors(name).let { lerp(it.first, it.second, 0.5f) }

    /** 卡片上的文字颜色：浅色底用深色字，深色/玻璃底用浅色字 */
    fun ink(name: String): Color = when {
        // 方块：实色块上永远白字 + 1px 深色投影，跟游戏里的物品名一样
        C.palette.pixel -> Color(0xFFF7F7F7)
        C.palette.paper -> C.palette.fg
        C.palette.dark -> Color(0xFFEDEFF7)
        else -> tone(name).ink
    }

    /** 兼容旧调用 */
    fun of(name: String): Color = fill(name)
}

/**
 * 形状参数。颜色换皮肤只影响颜色，这套管描边多粗、阴影偏多远、角多尖。
 * 纸墨 = 2dp 墨线 + 4dp 纯黑硬阴影 + 2dp 直角；经典 = 什么都不画（原有圆角卡片那套）。
 *
 * 这套参数现在挂在 [SkinKind] 上（每个皮肤一份），不再是三个写死的常量。
 */
data class Skin(
    val border: Dp,
    val shadow: Dp,
    val corner: Dp,
    /** 密集区域（课表七列）用的更细的参数，粗边会把字挤没 */
    val denseBorder: Dp,
    val denseShadow: Dp,
    /** 页面要不要铺纸纹点阵 */
    val grain: Boolean,
    /** 拉丁标签的字距，纸墨主题靠它做出印刷感 */
    val tracking: TextUnit,
    /** 方块主题的倒角：白上左 / 暗下右（内凹反过来），其它皮肤不画 */
    val bevel: Boolean = false,
    /**
     * 能力位：有框硬边（墨线描边 + 直角 + 硬投影）。
     * 界面里所有 `if (paper)` 都问的是这一位，而不是「你是不是纸墨」。
     */
    val framed: Boolean = true,
    /** 能力位：方块（倒角槽位、实色块、像素图标） */
    val blocky: Boolean = false,
    /**
     * 切角尺寸。> 0 时所有方角改成「右上 + 左下各切一刀」的装甲板造型，
     * 这是明日香皮肤最认得出的几何，别的皮肤留 0 就还是原来的直角/圆角。
     */
    val chamfer: Dp = 0.dp,
    /** 能力位：警示斜纹导轨（页头下面那条黑黄 45° 条，会慢慢爬） */
    val hazard: Boolean = false,
    /** 能力位：背景铺 CRT 扫描线 + 一条缓慢下移的亮带，代替纸纹点阵 */
    val scanlines: Boolean = false,
    /** 能力位：卡片四角画瞄准角标（HUD 取景框） */
    val brackets: Boolean = false,
    /** 能力位：界面动效（斜纹爬动、扫描带、结果淡入、查询扫光） */
    val motion: Boolean = false,
    /** 能力位：控制台风格的硬边图形图标（代替 material 线性图标） */
    val glyphs: Boolean = false,
    /** 能力位：操控台（查询按钮收进一块面板，点面板或执行键都能查，查询时跑控制台动效） */
    val console: Boolean = false,
)

object Skins {
    val plain = Skin(0.dp, 0.dp, 12.dp, 0.dp, 0.dp, false, TextUnit.Unspecified, framed = false)
    val paper = Skin(2.dp, 4.dp, 2.dp, 1.5.dp, 2.dp, true, 1.4.sp)
    /** 方块：2dp 纯黑边、没有投影（靠倒角做立体）、方角、紧凑配置 */
    val pixel = Skin(2.dp, 0.dp, 0.dp, 2.dp, 0.dp, false, 0.4.sp, bevel = true, blocky = true)

    /**
     * 明日香：纸墨的硬边硬阴影 + 装甲板切角 + 警示斜纹 + 扫描线 + 取景角标 + 动效。
     * 几何和纸墨同源，多出来的全是「这台机体自己的细节」。
     */
    val asuka = Skin(
        1.5.dp, 3.dp, 2.dp, 1.5.dp, 1.5.dp, false, 2.2.sp,
        chamfer = 7.dp, hazard = true, scanlines = true, brackets = true, motion = true,
        glyphs = true, console = true,
    )
}

/**
 * 界面所有「一块面」的形状都从这里取。
 * 明日香：右上 + 左下切角（EVA 的装甲板）；其它皮肤：照旧 [corner] 圆角/直角。
 */
fun skinShape(corner: Dp = S.corner): Shape =
    if (S.skin.chamfer > 0.dp) {
        CutCornerShape(topEnd = S.skin.chamfer, bottomStart = S.skin.chamfer)
    } else {
        RoundedCornerShape(corner)
    }

/**
 * 字体家族集中在这里，[TypeScale] 直接引用。
 * 中文两套都是系统自带的，只有方块皮肤额外带了 Zpix / Press Start 2P。
 */
object Fonts {
    /** 拉丁部分专用的窄体（Oswald，SIL OFL）。中文没有字形，会落到系统黑体 */
    val latin = FontFamily(
        Font(R.font.oswald_semibold, FontWeight.SemiBold),
        Font(R.font.oswald_bold, FontWeight.Bold),
    )

    /** 方块皮肤的中文：Zpix（12px 网格的像素字）。授权说明见 NOTICE.md：个人/教育免费，商用要买 */
    val zpix = FontFamily(Font(R.font.zpix))

    /** 方块皮肤的数字：Press Start 2P（SIL OFL）。只有拉丁字形，中文会逐字回落到系统字 */
    val digits = FontFamily(Font(R.font.press_start_2p))
}

/**
 * 一套排版。以前 T 里是 `if (pixel)` 硬分叉，加第三套字体就得再改一遍；
 * 现在每个皮肤带一份 [TypeScale]，T 只负责把它翻译成 TextStyle。
 *
 * 想给某张皮肤换字：改它枚举项里的 TypeScale；想给某一**张主题**单独换字：
 * 在 [Themes] 里加个覆盖表，不用碰界面。
 */
data class TypeScale(
    /** 正文/标题的中文字族；null = 系统黑体 */
    val cjk: FontFamily? = null,
    val titleWeight: FontWeight? = FontWeight.Black,
    val titleTracking: TextUnit = (-0.6).sp,
    val headWeight: FontWeight? = FontWeight.Black,
    val headTracking: TextUnit = (-0.3).sp,
    /** 大写拉丁标签（SlashMark 旁边那种印刷体小字） */
    val label: FontFamily? = null,
    val labelWeight: FontWeight? = FontWeight.SemiBold,
    val labelTracking: TextUnit = 1.6.sp,
    /** 小号数字/拉丁 */
    val num: FontFamily? = null,
    val numWeight: FontWeight? = FontWeight.SemiBold,
    /** 超过 [numBigFrom] 的数字换这个字族（像素点阵字很宽，小号会顶破窄列） */
    val numBig: FontFamily? = null,
    val numBigFrom: TextUnit = 15.sp,
    /** 数字的行高倍率；null = 不设 */
    val numLeading: Float? = null,
    /** 小字说明的行高倍率 */
    val noteLeading: Float = 1.45f,
)

object TypeScales {
    /** 经典：系统黑体 + Oswald 数字 */
    val plain = TypeScale(label = Fonts.latin, num = Fonts.latin)

    /** 纸墨：跟经典同一套字，靠字距和描边区分 */
    val paper = TypeScale(label = Fonts.latin, num = Fonts.latin)

    /** 明日香：跟纸墨同一套字，拉丁标签字距再拉开一点，像终端里的读数 */
    val asuka = TypeScale(label = Fonts.latin, num = Fonts.latin, labelTracking = 2.2.sp, titleTracking = (-0.8).sp)

    /** 方块：全 Zpix，大号数字换 Press Start 2P，像素字不能加假粗体、也没有负字距的余地 */
    val pixel = TypeScale(
        cjk = Fonts.zpix,
        titleWeight = null, titleTracking = 0.sp,
        headWeight = null, headTracking = 0.sp,
        label = Fonts.zpix, labelWeight = null, labelTracking = 0.5.sp,
        num = Fonts.zpix, numWeight = null, numBig = Fonts.digits, numBigFrom = 15.sp,
        numLeading = 1.1f,
    )
}

object S {
    val kind get() = C.palette.skin
    val skin get() = kind.geometry
    val typo get() = kind.typo
    val border get() = skin.border
    val shadow get() = skin.shadow
    val corner get() = skin.corner
    val denseBorder get() = skin.denseBorder
    val denseShadow get() = skin.denseShadow
    val grain get() = skin.grain
    val tracking get() = skin.tracking
}

/**
 * 字号表。之前 177 处 fontSize 是散着写的，改一次要翻十个文件，
 * 从这里开始新的界面只许用这几个函数取样式。
 */
object T {
    /** 拉丁部分专用的窄体（Oswald，SIL OFL） */
    val latin get() = Fonts.latin

    /** 方块皮肤的中文像素字（Zpix） */
    val zpix get() = Fonts.zpix

    /** 方块皮肤的数字点阵字（Press Start 2P） */
    val digits get() = Fonts.digits

    private val ts get() = S.typo

    /** 大标题 */
    fun title(size: TextUnit = 26.sp, color: Color = C.fg) = TextStyle(
        fontSize = size, fontFamily = ts.cjk, fontWeight = ts.titleWeight,
        letterSpacing = ts.titleTracking, color = color,
    )

    /** 小节标题 */
    fun head(size: TextUnit = 17.sp, color: Color = C.fg) = TextStyle(
        fontSize = size, fontFamily = ts.cjk, fontWeight = ts.headWeight,
        letterSpacing = ts.headTracking, color = color,
    )

    /** 正文 */
    fun body(size: TextUnit = 13.sp, color: Color = C.fg) =
        TextStyle(fontSize = size, fontFamily = ts.cjk, color = color)

    /** 小字说明 */
    fun note(size: TextUnit = 11.sp) = TextStyle(
        fontSize = size, fontFamily = ts.cjk, color = C.dim, lineHeight = size * ts.noteLeading,
    )

    /** 印刷标签：全大写拉丁 + 大字距，纸墨主题的灵魂之一；方块主题换成像素字（它也有大写拉丁） */
    fun label(size: TextUnit = 9.5.sp, color: Color = C.dim) = TextStyle(
        fontSize = size, fontFamily = ts.label, fontWeight = ts.labelWeight,
        letterSpacing = ts.labelTracking, color = color,
    )

    /** 纯数字/拉丁。方块皮肤的大号数字换 8×8 点阵字，小号仍用 Zpix 的半角数字 */
    fun num(size: TextUnit = 13.sp, color: Color = C.fg): TextStyle {
        val big = ts.numBig != null && size >= ts.numBigFrom
        return TextStyle(
            fontSize = size,
            fontFamily = if (big) ts.numBig else ts.num,
            fontWeight = if (big) null else ts.numWeight,
            lineHeight = ts.numLeading?.let { size * it } ?: TextUnit.Unspecified,
            color = color,
        )
    }
}

/** 存盘里的强调色是 "#RRGGBB" 字符串，坏值当没设过 */
fun parseAccent(hex: String): Color? = try {
    if (hex.isBlank()) null else Color(android.graphics.Color.parseColor(hex))
} catch (e: Exception) {
    null
}
