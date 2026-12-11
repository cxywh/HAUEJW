package com.cxywh.hauejw

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.delay

/**
 * 纸墨皮肤的原语。只有这几个东西知道"描边多粗、阴影偏多远"。
 * 页面只管拼，样式参数全在 [S] 里，想调手感改一处。
 */

/** 铺满父容器的纸纹点阵。用 drawPoints 一次画完，比几千个 drawCircle 便宜 */
@Composable
fun PaperBackdrop(modifier: Modifier = Modifier) {
    if (S.skin.scanlines) {
        ScanBackdrop(modifier)
        return
    }
    if (!C.palette.paper) return
    Box(
        modifier.fillMaxSize().drawWithCache {
            val step = 9.dp.toPx()
            val pts = ArrayList<Offset>(((size.width / step) * (size.height / step)).toInt().coerceAtLeast(16))
            var y = step * 0.5f
            while (y < size.height) {
                var x = step * 0.5f
                while (x < size.width) {
                    pts.add(Offset(x, y))
                    x += step
                }
                y += step
            }
            val c = C.dot
            val r = 1.1.dp.toPx()
            onDrawBehind { drawPoints(pts, PointMode.Points, c, r, StrokeCap.Round) }
        },
    )
}

/**
 * 驾驶舱背景：CRT 扫描线 + 一条慢慢往下回扫的亮带。
 * 扫描线是静态的（进 drawWithCache，只画一次），只有亮带每帧动——不烧电。
 */
@Composable
private fun ScanBackdrop(modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxSize().drawWithCache {
            val step = 4.dp.toPx()
            val c = C.dot
            onDrawBehind {
                var y = 0f
                while (y < size.height) {
                    drawRect(c, Offset(0f, y), Size(size.width, 1f))
                    y += step
                }
            }
        },
    )
    if (!S.skin.motion) return
    val pos by rememberInfiniteTransition(label = "scan").animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(tween(6600, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep",
    )
    Box(
        Modifier.fillMaxSize().drawBehind {
            val h = size.height * 0.20f
            val top = pos * (size.height + h) - h
            drawRect(
                Brush.verticalGradient(
                    listOf(Color.Transparent, C.accent.copy(alpha = 0.05f), Color.Transparent),
                    startY = top, endY = top + h,
                ),
                topLeft = Offset(0f, top), size = Size(size.width, h),
            )
            // 亮带下缘一根细线，像 CRT 的回扫前沿
            drawRect(C.accent.copy(alpha = 0.12f), Offset(0f, top + h * 0.55f), Size(size.width, 1f))
        },
    )
}

/**
 * 警示斜纹导轨：黑底 + 琥珀 45° 条 + 上下红边，慢慢往右爬（12s 一圈，眼睛不累）。
 * 没开 hazard 的皮肤不会调到这里。
 */
@Composable
fun HazardRail(modifier: Modifier = Modifier, animating: Boolean = S.skin.motion) {
    val scroll = if (animating) {
        rememberInfiniteTransition(label = "hazard").animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
            label = "shift",
        ).value
    } else {
        0f
    }
    Canvas(modifier.fillMaxWidth()) {
        val h = size.height
        if (h <= 0f) return@Canvas
        val stripe = h * 0.55f
        val period = stripe * 2f
        val skew = h * 0.62f
        drawRect(Color(0xFF100E0D), size = Size(size.width, h))
        val amber = C.palette.noon
        var x = -period + scroll * period - skew
        while (x < size.width + skew) {
            drawPath(
                Path().apply {
                    moveTo(x, h); lineTo(x + stripe, h)
                    lineTo(x + stripe + skew, 0f); lineTo(x + skew, 0f)
                    close()
                },
                amber,
            )
            x += period
        }
        val edge = 1.2.dp.toPx()
        drawRect(C.accent, Offset(0f, 0f), Size(size.width, edge))
        drawRect(C.accent, Offset(0f, h - edge), Size(size.width, edge))
    }
}

/**
 * 卡片四角瞄准角标：只画没被切掉的那两个角（左上、右下），
 * 切角 + 角标一起才是"装甲板 + 取景框"。
 */
fun Modifier.bracketFrame(inset: Dp = 2.dp, len: Dp = 10.dp, thick: Dp = 2.dp): Modifier {
    if (!S.skin.brackets) return this
    val col = C.accent
    return drawBehind {
        val i = inset.toPx()
        val l = len.toPx()
        val t = thick.toPx()
        val w = size.width
        val h = size.height
        // 左上
        drawRect(col, Offset(i, i), Size(l, t))
        drawRect(col, Offset(i, i), Size(t, l))
        // 右下
        drawRect(col, Offset(w - i - l, h - i - t), Size(l, t))
        drawRect(col, Offset(w - i - t, h - i - l), Size(t, l))
    }
}

/** 结果卡进场：淡入 + 微微上浮，只有开了 motion 的皮肤才动 */
@Composable
fun Modifier.appear(index: Int = 0): Modifier {
    if (!S.skin.motion) return this
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(18L * index)
        shown = true
    }
    val alpha by animateFloatAsState(if (shown) 1f else 0f, tween(220), label = "appearA")
    val lift by animateFloatAsState(if (shown) 0f else 10f, tween(260), label = "appearY")
    val px = with(LocalDensity.current) { lift.dp.toPx() }
    return graphicsLayer {
        this.alpha = alpha
        translationY = px
    }
}


/**
 * 纸卡：一块底色 + 墨线描边 + 右下角硬阴影（纯色、不模糊）。
 * 阴影画在预留出来的 padding 区里，所以外层必须留 [shadow] 的边距，否则会被屏幕切掉。
 */
@Composable
fun InkPanel(
    modifier: Modifier = Modifier,
    bg: Color = C.card,
    border: Dp = S.border,
    shadow: Dp = S.shadow,
    corner: Dp = S.corner,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = skinShape(corner)
    Box(modifier.padding(end = shadow, bottom = shadow)) {
        if (shadow > 0.dp) {
            Box(
                Modifier.matchParentSize().offset(x = shadow, y = shadow)
                    .clip(shape).background(C.shadow),
            )
        }
        Column(
            Modifier.fillMaxWidth().clip(shape).background(bg)
                .then(if (border > 0.dp) Modifier.border(border, C.ink, shape) else Modifier)
                .pixelBevel()
                .bracketFrame(),
            content = content,
        )
    }
}

/**
 * 印章按钮：按下去阴影收起、整块下沉，像真盖了一下。
 * loading 时左边转个小圈，文字照旧。
 */
@Composable
fun InkButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    onClick: () -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sh = if (pressed && enabled) S.shadow * 0.4f else S.shadow
    val sink = S.shadow - sh
    val shape = skinShape()
    // 不可用时不能只是把主色调暗——深色按钮看着像能按。改成纸面 + 灰字 + 淡阴影
    // 但「正在查」不算不可用：红底留着，靠里面的警示条/转圈说明状态
    val live = enabled || loading
    val bgCol = if (live) C.accent else C.card
    val fgCol = if (live) C.onAccent else C.dim
    val shCol = if (enabled) C.shadow else C.shadow.copy(alpha = 0.30f)
    Box(modifier.padding(end = S.shadow, bottom = S.shadow)) {
        if (sh > 0.dp) {
            Box(Modifier.matchParentSize().offset(x = sh, y = sh).clip(shape).background(shCol))
        }
        Row(
            Modifier.fillMaxWidth().offset(x = sink, y = sink)
                .clip(shape)
                .background(bgCol)
                .then(if (S.border > 0.dp) Modifier.border(S.border, C.ink.copy(alpha = if (live) 1f else 0.45f), shape) else Modifier)
                .pixelBevel(inset = pressed && enabled)
                .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
                .padding(vertical = 14.dp, horizontal = 18.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (loading) {
                if (S.skin.hazard) {
                    HazardRail(Modifier.width(30.dp).height(10.dp))
                } else {
                    CircularProgressIndicator(
                        color = C.onAccent, strokeWidth = 2.dp,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text,
                style = TextStyle(
                    fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = fgCol,
                    letterSpacing = 0.6.sp,
                ),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 方角开关：选中填主色、滑块压白，没选中是纸面上一枚墨点 */
@Composable
fun InkSwitch(
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = skinShape()
    Box(
        modifier.size(width = 44.dp, height = 24.dp).clip(shape)
            .background(if (checked) C.accent else C.card)
            .then(if (S.border > 0.dp) Modifier.border(S.border, C.ink, shape) else Modifier)
            .pixelBevel(inset = true)
            .clickable { onChange(!checked) }
            .padding(3.dp),
    ) {
        Box(
            Modifier.size(16.dp)
                .align(if (checked) Alignment.CenterEnd else Alignment.CenterStart)
                .background(if (checked) C.onAccent else C.ink),
        )
    }
}

/** 带框输入框。刻意不用 OutlinedTextField：那个的圆角和描边改不动 */
@Composable
fun InkField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    singleLine: Boolean = true,
    minHeight: Dp = 0.dp,
) {
    val shape = skinShape()
    Box(
        modifier.fillMaxWidth().then(if (minHeight > 0.dp) Modifier.heightIn(min = minHeight) else Modifier)
            .clip(shape).background(C.card)
            .then(if (S.border > 0.dp) Modifier.border(S.border, C.ink, shape) else Modifier)
            .pixelBevel(inset = true)
            .padding(horizontal = 14.dp, vertical = 16.dp),
    ) {
        if (value.isEmpty()) {
            Text(label, style = TextStyle(fontSize = 15.sp, color = C.dim))
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(fontSize = 15.sp, color = C.fg),
            singleLine = singleLine,
            cursorBrush = SolidColor(C.accent),
            keyboardOptions = keyboardOptions,
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** 分段控件：一条墨线框里切几格，选中的那格吃主色 */
@Composable
fun InkSegmented(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = skinShape()
    Row(
        modifier.height(IntrinsicSize.Min).clip(shape)
            .then(if (S.border > 0.dp) Modifier.border(S.border, C.ink, shape) else Modifier)
            .pixelBevel(),
    ) {
        options.forEachIndexed { i, s ->
            val sel = i == selected
            Box(
                Modifier.weight(1f).fillMaxHeight()
                    .background(if (sel) C.accent else C.card)
                    .clickable { onSelect(i) }
                    .padding(vertical = 10.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    s,
                    style = TextStyle(
                        fontSize = 12.5.sp,
                        fontWeight = if (sel) androidx.compose.ui.text.font.FontWeight.Bold
                        else androidx.compose.ui.text.font.FontWeight.Normal,
                        color = if (sel) C.onAccent else C.fg,
                    ),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (i < options.lastIndex) {
                Box(Modifier.width(if (S.border > 0.dp) S.border else 1.dp).fillMaxHeight().background(C.ink))
            }
        }
    }
}

/**
 * 节标题：红色斜杠 + 中文粗标题 + 灰色大写拉丁 + 一根细线拉到右边。
 * 参考图里每一段都是这个开头，是整套界面最认得出的一笔。
 */
@Composable
fun SlashMark(w: Dp = 6.dp, h: Dp = 17.dp) {
    Canvas(Modifier.size(w, h)) {
        val hw = size.height
        val sw = size.width
        val s = sw * 0.5f
        drawPath(
            Path().apply {
                moveTo(s, 0f); lineTo(sw, 0f); lineTo(sw - s, hw); lineTo(0f, hw); close()
            },
            C.accent,
        )
    }
}

@Composable
fun SlashHeader(zh: String, en: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SlashMark()
        Spacer(Modifier.width(8.dp))
        Text(zh, style = T.head(19.sp))
        Spacer(Modifier.width(8.dp))
        if (en.isNotBlank()) {
            Text(en.uppercase(), style = T.label(9.5.sp, C.fgSub), maxLines = 1)
        }
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f).height(1.dp).background(C.ink.copy(alpha = 0.30f)))
    }
    if (S.skin.hazard) {
        HazardRail(Modifier.height(4.dp), animating = false)
        Spacer(Modifier.height(8.dp))
    }
}

/** 小标签：一个细框，用来标「中」「晚」「今天」这种 */
@Composable
fun InkTag(text: String, color: Color = C.ink, modifier: Modifier = Modifier) {
    Box(
        modifier.border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(1.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    ) {
        Text(text, style = TextStyle(fontSize = 9.sp, color = color, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
    }
}

/** 空态提示条：一条左边有墨线的纸片 */
@Composable
fun InkNote(text: String, modifier: Modifier = Modifier, color: Color = C.fgSub) {
    Row(
        modifier.fillMaxWidth()
            .then(if (C.palette.pixel) Modifier.background(C.card) else Modifier.background(C.selBg))
            .then(if (C.palette.pixel) Modifier.border(1.5.dp, Color.Black).pixelBevel(inset = true) else Modifier)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(2.dp).height(13.dp).background(C.accent))
        Spacer(Modifier.width(9.dp))
        Text(text, style = T.body(11.5.sp, color), textAlign = TextAlign.Start)
    }
}

/**
 * 分组小标题：一道短朱红横线 + 字距撑开的小字。
 * 中文不能进 Oswald（那个字体没有中文字形，会掉豆腐块），所以只用系统字重压一档。
 */
@Composable
fun InkGroupLabel(text: String, modifier: Modifier = Modifier) {
    Row(modifier.padding(vertical = 1.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(10.dp).height(2.dp).background(C.accent))
        Spacer(Modifier.width(6.dp))
        Text(
            text,
            style = TextStyle(fontSize = 10.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, letterSpacing = 1.1.sp),
            color = C.fgSub,
        )
    }
}

/**
 * 纸张主题下的按钮替身。
 *
 * 面板里原本直接用的是 Material 的 Button / TextButton / Switch —— 它们自带 50% 圆角的药丸造型，
 * 跟纸墨的直角墨框放在一起像贴错页的贴纸。这里按 [C.palette].paper 分流：纸墨走自绘方角按钮，
 * 经典主题原样交给 Material，老用户看到的还是原来那套。
 *
 * 参数表刻意和 Material 对齐（colors / content 都是照抄的），调用处只要把名字换掉即可，
 * 不用逐个改写 onClick 的身子。
 */
@Composable
fun AppButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    content: @Composable RowScope.() -> Unit,
) {
    if (!C.palette.paper) {
        Button(
            onClick = onClick, modifier = modifier, enabled = enabled,
            shape = RoundedCornerShape(50), colors = colors, content = content,
        )
        return
    }
    val shape = skinShape()
    val shCol = if (enabled) C.shadow else C.shadow.copy(alpha = 0.30f)
    Box(modifier.padding(end = S.shadow, bottom = S.shadow)) {
        Box(Modifier.matchParentSize().offset(x = S.shadow, y = S.shadow).clip(shape).background(shCol))
        Row(
            Modifier.fillMaxWidth().clip(shape)
                .background(if (enabled) C.accent else C.card)
                .then(
                    if (S.border > 0.dp) {
                        Modifier.border(S.border, C.ink.copy(alpha = if (enabled) 1f else 0.45f), shape)
                    } else {
                        Modifier
                    },
                )
                .clickable(enabled = enabled, onClick = onClick)
                .padding(vertical = 12.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(LocalContentColor provides (if (enabled) C.onAccent else C.dim)) {
                content()
            }
        }
    }
}

/** 次要动作：纸墨下就是一枚可以点的字（不带底色），经典主题仍是 Material 的 TextButton */
@Composable
fun AppTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    content: @Composable RowScope.() -> Unit,
) {
    if (!C.palette.paper) {
        TextButton(onClick = onClick, modifier = modifier, enabled = enabled, colors = colors, content = content)
        return
    }
    Row(
        modifier.clip(skinShape())
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides if (enabled) C.accent else C.dim) { content() }
    }
}

/** 开关：纸墨走方角墨点开关，经典主题仍是 Material 的 Switch */
@Composable
fun AppSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (C.palette.paper) {
        InkSwitch(checked, onCheckedChange, modifier)
    } else {
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier)
    }
}

/** 用于 BoxScope 内容的辅助：把内容压到父容器中心 */
@Composable
fun BoxScope.center(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}

/**
 * 方块皮肤的倒角：不靠阴影，靠四条 2dp 的亮/暗边做出「凸起」或「凹陷」。
 * 外凸 = 白上左 / #555 下右；内凹（槽位、输入框）= 反过来。
 * 其它皮肤直接返回原 Modifier，一笔都不画。
 */
fun Modifier.pixelBevel(inset: Boolean = false, w: Dp = 2.dp): Modifier {
    if (!S.skin.bevel) return this
    return this.drawBehind {
        val px = w.toPx()
        val bw = (if (S.border > 0.dp) S.border else 0.dp).toPx()
        val l = bw
        val t = bw
        val r = size.width - bw
        val b = size.height - bw
        val w1 = r - l
        val h1 = b - t
        if (w1 > px * 2 && h1 > px * 2) {
            val hi = if (inset) Color(0xFF373737) else Color.White
            val lo = if (inset) Color.White else Color(0xFF555555)
            drawRect(hi, topLeft = Offset(l, t), size = Size(w1, px))
            drawRect(hi, topLeft = Offset(l, t), size = Size(px, h1))
            drawRect(lo, topLeft = Offset(l, b - px), size = Size(w1, px))
            drawRect(lo, topLeft = Offset(r - px, t), size = Size(px, h1))
        }
    }
}


/**
 * 机甲操控台：把「查询」按钮收进一块控制台面板里——左边状态灯组、中间执行键、右边读数。
 * 只有开了 console 能力位的皮肤（明日香）走这条分支，其它皮肤还是「按钮 + 共 N 门」那一行。
 * 点面板任何地方都算按下去；查询中灯组跑马、面板里扫一条亮带、执行键里跑警示条。
 */
@Composable
fun QueryConsole(
    title: String,
    unit: String,
    count: Int,
    busy: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val t = rememberInfiniteTransition(label = "console")
    val chase by t.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
        label = "chase",
    )
    val sweep by t.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep",
    )

    val shape = skinShape()
    val pressable = enabled && !busy
    Box(Modifier.fillMaxWidth().padding(end = S.shadow, bottom = S.shadow)) {
        if (S.shadow > 0.dp) {
            Box(Modifier.matchParentSize().offset(x = S.shadow, y = S.shadow).clip(shape).background(C.shadow))
        }
        Column(
            Modifier.fillMaxWidth().clip(shape).background(C.card)
                .then(if (S.border > 0.dp) Modifier.border(S.border, C.ink, shape) else Modifier)
                .bracketFrame()
                .clickable(enabled = pressable, onClick = onClick)
                .drawBehind {
                    if (!busy || !S.skin.motion) return@drawBehind
                    val w = 90.dp.toPx()
                    val x = sweep * (size.width + w) - w
                    drawRect(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, C.accent.copy(alpha = 0.16f), Color.Transparent),
                            startX = x, endX = x + w,
                        ),
                        topLeft = Offset(x, 0f), size = Size(w, size.height),
                    )
                }
                .padding(horizontal = 11.dp, vertical = 13.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LampStack(chase, busy)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(
                        "$title · 查询",
                        style = TextStyle(fontSize = 9.sp, letterSpacing = 1.2.sp, color = C.dim),
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        Modifier.fillMaxWidth().clip(CutCornerShape(topEnd = 9.dp, bottomStart = 9.dp))
                            .background(if (busy) C.accent.copy(alpha = 0.55f) else C.accent)
                            .border(1.dp, C.ink, CutCornerShape(topEnd = 9.dp, bottomStart = 9.dp))
                            .clickable(enabled = pressable, onClick = onClick)
                            .padding(horizontal = 15.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (busy) {
                            HazardRail(Modifier.width(26.dp).height(8.dp))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            if (busy) "同步中…" else "执行查询",
                            style = TextStyle(
                                fontSize = 13.sp, fontWeight = FontWeight.Bold,
                                color = C.onAccent, letterSpacing = 0.6.sp,
                            ),
                            maxLines = 1,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        if (busy) "SYNC" else "STANDBY",
                        style = TextStyle(
                            fontSize = 9.sp, letterSpacing = 1.8.sp, fontWeight = FontWeight.Bold,
                            color = if (busy) C.accent else C.dim,
                        ),
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "共 $count$unit",
                        style = TextStyle(fontSize = 11.sp, color = C.fgSub),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** 操控台左边的灯组：待机时最亮一颗，查询时按行跑马 */
@Composable
private fun LampStack(phase: Float, busy: Boolean) {
    val step = (phase * 6f).toInt()
    val plate = skinShape(2.dp)
    Column(
        Modifier.clip(plate).background(C.bg)
            .border(1.dp, C.ink.copy(alpha = 0.45f), plate)
            .padding(horizontal = 5.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        repeat(3) { r ->
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(2) { c ->
                    val i = r * 2 + c
                    val lit = if (busy) (i + step) % 3 == 0 else i == 0
                    Box(
                        Modifier.size(6.dp).background(
                            when {
                                !lit -> C.dim.copy(alpha = 0.30f)
                                busy -> C.accent
                                else -> C.pass
                            },
                        ),
                    )
                }
            }
        }
    }
}
