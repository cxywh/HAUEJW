package com.cxywh.hauejw

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 主题目录的守卫测试。
 *
 * 以后加主题最容易犯的三个错，都在这里挡掉：
 *  - 加了 Palette 却忘了挂到某套皮肤的 dayId/nightId 上（外观面板里看不见它）
 *  - 两套主题用了同一个 id（存档里存的是 id，撞了就换不回来）
 *  - 新皮肤忘了给几何参数或排版（SkinKind 的构造参数有默认值也挡不住手滑）
 */
class ThemeCatalogTest {

    @Test
    fun `主题 id 不重复`() {
        val ids = Palettes.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `每套皮肤的白天和夜晚都能解析到对应主题`() {
        Themes.kinds.forEach { kind ->
            val day = Themes.day(kind)
            val night = Themes.night(kind)
            assertEquals("皮肤 ${kind.title} 的白天主题 id 写错了", kind, day.skin)
            assertEquals("皮肤 ${kind.title} 的夜晚主题 id 写错了", kind, night.skin)
            assertFalse("${day.id} 应该是白天主题", day.dark)
            assertTrue("${night.id} 应该是夜晚主题", night.dark)
        }
    }

    @Test
    fun `没有孤儿配色`() {
        val registered = Themes.all.map { it.id }.toSet()
        val orphans = Palettes.all.map { it.id }.filter { it !in registered }
        assertTrue("这些配色没挂到任何皮肤上：$orphans", orphans.isEmpty())
    }

    @Test
    fun `每套皮肤都有几何与排版`() {
        Themes.kinds.forEach { kind ->
            // 抓一下即可：SkinKind 里是构造参数，取不出来就编译不过
            kind.geometry.border
            kind.typo.noteLeading
            assertTrue("${kind.title} 的字号倍率不该是 0", kind.typo.noteLeading > 0f)
        }
    }

    @Test
    fun `按皮肤切白天夜晚只换 id`() {
        Themes.kinds.forEach { kind ->
            assertEquals(kind.dayId, Themes.idOf(kind, night = false))
            assertEquals(kind.nightId, Themes.idOf(kind, night = true))
        }
    }

    @Test
    fun `主色上的字按亮度取白或墨`() {
        // 深紫底配白字，浅黄底配墨字
        val light = C.byId("light")
        assertEquals(Color.White, light.copy(accent = Color(0xFF4F46E5)).onAccent)
        assertEquals(Color(0xFF14110C), light.copy(accent = Color(0xFFFFE066)).onAccent)
    }
}
