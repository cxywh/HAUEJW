package com.cxywh.hauejw

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * 明日香皮肤专用的图标：一套 24×24 网格、2.1 单位线宽的硬边图形。
 *
 * 和另外两套的区别是「语汇」：material 是圆头线性图标，方块是 12×12 像素画，
 * 这套是仪表盘/军装那种直角 + 45° 斜切的模板字，配一两个实心块做重量。
 * 全部用 Canvas 画，任意尺寸都锐利，不依赖矢量资源，也不受系统字体影响。
 */
internal enum class Glyph {
    Home, Chart, Doc, Person, Search, Edit, Refresh, Share, Bolt, Widget, Mail, Gear, Bell, Menu, Info, Exit,
}

private const val GRID = 24f
private const val LW = 2.1f

@Composable
internal fun GlyphIcon(
    glyph: Glyph,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    accent: Color = tint,
    size: androidx.compose.ui.unit.Dp = 22.dp,
) {
    Canvas(modifier.size(size)) { drawGlyph(glyph, tint, accent) }
}

private fun DrawScope.drawGlyph(g: Glyph, c: Color, a: Color) {
    val u = size.minDimension / GRID
    val ox = (size.width - GRID * u) / 2f
    val oy = (size.height - GRID * u) / 2f
    fun pt(x: Float, y: Float) = Offset(ox + x * u, oy + y * u)
    fun line(x1: Float, y1: Float, x2: Float, y2: Float, w: Float = LW, col: Color = c) =
        drawLine(col, pt(x1, y1), pt(x2, y2), strokeWidth = w * u, cap = StrokeCap.Butt)

    fun poly(vararg xy: Float, w: Float = LW, col: Color = c, close: Boolean = true) {
        val p = Path()
        var i = 0
        while (i < xy.size) {
            val x = pt(xy[i], xy[i + 1])
            if (i == 0) p.moveTo(x.x, x.y) else p.lineTo(x.x, x.y)
            i += 2
        }
        if (close) p.close()
        drawPath(p, col, style = Stroke(width = w * u, cap = StrokeCap.Butt))
    }

    fun solid(vararg xy: Float, col: Color = c) {
        val p = Path()
        var i = 0
        while (i < xy.size) {
            val x = pt(xy[i], xy[i + 1])
            if (i == 0) p.moveTo(x.x, x.y) else p.lineTo(x.x, x.y)
            i += 2
        }
        p.close()
        drawPath(p, col)
    }

    fun box(x: Float, y: Float, w: Float, h: Float, col: Color = c, lw: Float = LW) =
        drawRect(col, pt(x, y), Size(w * u, h * u), style = Stroke(width = lw * u))

    fun fill(x: Float, y: Float, w: Float, h: Float, col: Color = c) =
        drawRect(col, pt(x, y), Size(w * u, h * u))

    when (g) {
        // 课表：房子。屋顶是 45° 折线，门口留空，门楣一道实心当"门"
        Glyph.Home -> {
            line(3.5f, 11f, 12f, 3.5f)
            line(12f, 3.5f, 20.5f, 11f)
            line(6f, 11.2f, 6f, 20.5f)
            line(18f, 11.2f, 18f, 20.5f)
            line(6f, 20.5f, 18f, 20.5f)
            fill(9.8f, 14.5f, 4.4f, 6f, a)
        }

        // 成绩：三根柱子，最高那根吃强调色
        Glyph.Chart -> {
            line(3.5f, 20.5f, 20.5f, 20.5f)
            fill(5.4f, 13.2f, 3.4f, 7.3f)
            fill(10.3f, 8.6f, 3.4f, 11.9f, a)
            fill(15.2f, 11.4f, 3.4f, 9.1f)
            line(3.5f, 7.4f, 7.4f, 7.4f, 1.4f, c.copy(alpha = 0.5f))
        }

        // 考试：右上切角的卷子 + 三道杠
        Glyph.Doc -> {
            poly(5f, 3.5f, 15.5f, 3.5f, 19f, 7f, 19f, 20.5f, 5f, 20.5f)
            line(8.2f, 9f, 15.8f, 9f, 1.7f)
            line(8.2f, 13f, 15.8f, 13f, 1.7f)
            line(8.2f, 17f, 12.8f, 17f, 1.7f)
            fill(15.5f, 3.5f, 3.5f, 3.5f, a)
        }

        // 我的：肩线 + 切角头，像驾驶服里的剪影
        Glyph.Person -> {
            poly(9.2f, 3.4f, 14.8f, 3.4f, 16f, 4.6f, 16f, 8.4f, 14.8f, 9.6f, 9.2f, 9.6f, 8f, 8.4f, 8f, 4.6f)
            poly(3.6f, 20.5f, 3.6f, 17.4f, 5.4f, 15.6f, 9f, 14.2f, 15f, 14.2f, 18.6f, 15.6f, 20.4f, 17.4f, 20.4f, 20.5f)
        }

        // 空闲教室：放大镜
        Glyph.Search -> {
            drawCircle(c, radius = 5.6f * u, center = pt(10.4f, 10.4f), style = Stroke(width = LW * u))
            line(14.6f, 14.6f, 19.6f, 19.6f, 2.4f)
        }

        // 本地修改：笔身 + 笔尖
        Glyph.Edit -> {
            solid(5.2f, 19.4f, 6.6f, 14.6f, 15.2f, 6f, 18f, 8.8f, 8.8f, 17.6f)
            fill(4.4f, 19.6f, 2.6f, 2.6f, a)
            line(13.6f, 7.6f, 16.4f, 10.4f, 1.4f, Color.Black.copy(alpha = 0.25f))
        }

        // 更新课表：缺口圆环 + 箭头
        Glyph.Refresh -> {
            drawArc(
                c, startAngle = 35f, sweepAngle = 285f, useCenter = false,
                topLeft = pt(4f, 4f), size = Size(16f * u, 16f * u),
                style = Stroke(width = LW * u, cap = StrokeCap.Butt),
            )
            solid(17.6f, 2.6f, 20.6f, 6.6f, 15.4f, 6.4f, col = a)
        }

        // 导入导出：三个节点 + 两根连线
        Glyph.Share -> {
            line(8.4f, 12f, 16f, 6.6f, 1.8f)
            line(8.4f, 12f, 16f, 17.4f, 1.8f)
            drawCircle(c, radius = 2.1f * u, center = pt(6.6f, 12f))
            drawCircle(c, radius = 2.1f * u, center = pt(17.6f, 6.2f))
            drawCircle(c, radius = 2.1f * u, center = pt(17.6f, 17.8f))
        }

        // 电费：闪电
        Glyph.Bolt -> solid(13.6f, 2.6f, 5.6f, 13.6f, 10.8f, 13.6f, 9.2f, 21.4f, 18.4f, 10.2f, 13.2f, 10.2f)

        // 桌面小组件：窗口 + 分格
        Glyph.Widget -> {
            box(4f, 5f, 16f, 14f)
            line(4f, 9f, 20f, 9f, 1.7f)
            line(12f, 9f, 12f, 19f, 1.7f, c.copy(alpha = 0.75f))
            fill(15.6f, 5.6f, 3.4f, 2.8f, a)
        }

        // 回声洞：信封
        Glyph.Mail -> {
            box(4f, 6.4f, 16f, 11.2f)
            poly(4.8f, 7.2f, 12f, 13.2f, 19.2f, 7.2f, w = 1.7f, close = false)
            fill(4f, 6.4f, 3.2f, 2f, a)
        }

        // 外观：推子
        Glyph.Gear -> {
            line(3.6f, 7.4f, 20.4f, 7.4f, 1.7f)
            line(3.6f, 12f, 20.4f, 12f, 1.7f)
            line(3.6f, 16.6f, 20.4f, 16.6f, 1.7f)
            fill(6.4f, 5.2f, 3.4f, 4.4f)
            fill(14.2f, 9.8f, 3.4f, 4.4f, a)
            fill(9f, 14.4f, 3.4f, 4.4f)
        }

        // 课前提醒：铃
        Glyph.Bell -> {
            poly(6.6f, 17f, 6.6f, 10.4f, 9.2f, 7.2f, 14.8f, 7.2f, 17.4f, 10.4f, 17.4f, 17f, close = false)
            line(4.4f, 17f, 19.6f, 17f, 2.2f)
            fill(10.4f, 18.6f, 3.2f, 2.2f, a)
        }

        // 菜单顺序：三道杠，末道短一截
        Glyph.Menu -> {
            line(4f, 7.6f, 20f, 7.6f, 2.2f)
            line(4f, 12f, 20f, 12f, 2.2f)
            line(4f, 16.4f, 14f, 16.4f, 2.2f)
            fill(16.4f, 15.2f, 3.6f, 2.4f, a)
        }

        // 关于：信息环
        Glyph.Info -> {
            drawCircle(c, radius = 8f * u, center = pt(12f, 12f), style = Stroke(width = LW * u))
            fill(10.9f, 6.8f, 2.2f, 2.2f)
            fill(10.9f, 10.6f, 2.2f, 6.4f, a)
        }

        // 退出登录：门 + 外出的箭头
        Glyph.Exit -> {
            poly(4.6f, 3.6f, 12.4f, 3.6f, 12.4f, 20.4f, 4.6f, 20.4f)
            line(12.4f, 12f, 20f, 12f, 2.1f)
            solid(17.2f, 8.8f, 20.8f, 12f, 17.2f, 15.2f)
        }
    }
}
