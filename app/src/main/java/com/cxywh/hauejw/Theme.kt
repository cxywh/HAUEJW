package com.cxywh.hauejw

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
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
) {
    /** 「有框」皮肤：墨线描边、直角、硬阴影那一套（纸墨和方块都算） */
    val paper: Boolean get() = skin != SkinKind.PLAIN

    /** 方块皮肤：额外的倒角、槽位、实色方块 */
    val pixel: Boolean get() = skin == SkinKind.PIXEL
}

enum class SkinKind { PLAIN, PAPER, PIXEL }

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

    val all = listOf(ink, inkNight, mc, mcNight, light, dark)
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
     * 主色上的字。按主色亮度选白字或墨字，而不是只看深浅主题——
     * 强调色是可以换的，换成赭黄底再配白字就糊了。
     */
    val onAccent: Color
        get() {
            val a = state.accent
            val lum = 0.2126f * a.red + 0.7152f * a.green + 0.0722f * a.blue
            val darkInk = Color(0xFF14110C)
            return when {
                state.dark -> if (lum > 0.5f) darkInk else Color.White
                lum > 0.62f -> darkInk
                else -> Color.White
            }
        }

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
    val tracking: androidx.compose.ui.unit.TextUnit,
    /** 方块主题的倒角：白上左 / 暗下右（内凹反过来），其它皮肤不画 */
    val bevel: Boolean = false,
)

object Skins {
    val plain = Skin(0.dp, 0.dp, 12.dp, 0.dp, 0.dp, false, androidx.compose.ui.unit.TextUnit.Unspecified)
    val paper = Skin(2.dp, 4.dp, 2.dp, 1.5.dp, 2.dp, true, 1.4.sp)
    /** 方块：2dp 纯黑边、没有投影（靠倒角做立体）、方角、紧凑配置 */
    val pixel = Skin(2.dp, 0.dp, 0.dp, 2.dp, 0.dp, false, 0.4.sp, bevel = true)
}

object S {
    val skin get() = when (C.palette.skin) {
        SkinKind.PAPER -> Skins.paper
        SkinKind.PIXEL -> Skins.pixel
        SkinKind.PLAIN -> Skins.plain
    }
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
    /** 拉丁部分专用的窄体（Oswald，SIL OFL）。中文没有字形，会落到系统黑体 */
    val latin = FontFamily(
        Font(R.font.oswald_semibold, FontWeight.SemiBold),
        Font(R.font.oswald_bold, FontWeight.Bold),
    )

    /** 方块皮肤的中文：Zpix（12px 网格的像素字）。授权说明见 NOTICE.md：个人/教育免费，商用要买 */
    val zpix = FontFamily(Font(R.font.zpix))

    /** 方块皮肤的数字：Press Start 2P（SIL OFL）。只有拉丁字形，中文会逐字回落到系统字 */
    val digits = FontFamily(Font(R.font.press_start_2p))

    /** 方块皮肤下的字型开关：像素字只有一个字重，合成粗体会糊，也没有负字距的余地 */
    private val pixel get() = C.palette.pixel

    /** 大标题：中文走系统黑体，靠字重和负字距压紧；方块主题换像素字，去掉假粗体和负字距 */
    fun title(size: TextUnit = 26.sp, color: Color = C.fg) = if (pixel) {
        TextStyle(fontSize = size, fontFamily = zpix, color = color)
    } else {
        TextStyle(fontSize = size, fontWeight = FontWeight.Black, letterSpacing = (-0.6).sp, color = color)
    }

    fun head(size: TextUnit = 17.sp, color: Color = C.fg) = if (pixel) {
        TextStyle(fontSize = size, fontFamily = zpix, color = color)
    } else {
        TextStyle(fontSize = size, fontWeight = FontWeight.Black, letterSpacing = (-0.3).sp, color = color)
    }

    fun body(size: TextUnit = 13.sp, color: Color = C.fg) =
        TextStyle(fontSize = size, fontFamily = if (pixel) zpix else null, color = color)

    /** 小字说明 */
    fun note(size: TextUnit = 11.sp) = TextStyle(
        fontSize = size, fontFamily = if (pixel) zpix else null, color = C.dim, lineHeight = size * 1.45f,
    )

    /** 印刷标签：全大写拉丁 + 大字距，纸墨主题的灵魂之一；方块主题换成像素字（它也有大写拉丁） */
    fun label(size: TextUnit = 9.5.sp, color: Color = C.dim) = if (pixel) {
        TextStyle(fontSize = size, fontFamily = zpix, letterSpacing = 0.5.sp, color = color)
    } else {
        TextStyle(
            fontSize = size, fontFamily = latin, fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.6.sp, color = color,
        )
    }

    /** 纯数字/拉丁，窄体；方块主题换成 8×8 点阵的数字 */
    fun num(size: TextUnit = 13.sp, color: Color = C.fg) = if (pixel) {
        // Press Start 2P 的一个字占满 1em：课表节次列只有二十来 dp，13sp 的「10」会被挤成两行，
        // 7.5sp 的「08:30」会被顶出窄列。所以 15sp 以下退回 Zpix 的半角数字，大号数字才用点阵字。
        TextStyle(
            fontSize = size, fontFamily = if (size >= 15.sp) digits else zpix,
            lineHeight = size * 1.1f, color = color,
        )
    } else {
        TextStyle(fontSize = size, fontFamily = latin, fontWeight = FontWeight.SemiBold, color = color)
    }
}

/** 存盘里的强调色是 "#RRGGBB" 字符串，坏值当没设过 */
fun parseAccent(hex: String): Color? = try {
    if (hex.isBlank()) null else Color(android.graphics.Color.parseColor(hex))
} catch (e: Exception) {
    null
}
