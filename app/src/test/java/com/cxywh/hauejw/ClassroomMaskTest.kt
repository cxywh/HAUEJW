package com.cxywh.hauejw

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 空闲教室接口的位掩码。
 *
 * 教务那边：第 N 周 = 2^(N-1)（zcd），节次按 1-4 / 5-8 / 9-11 分三段（jcd）。
 * 这些数字是接口协议，钉在测试里，写错了不用连教务也能发现。
 */
class ClassroomMaskTest {

    @Test
    fun `周次掩码`() {
        assertEquals(1, ClassroomApi.weekMask(1))
        assertEquals(2, ClassroomApi.weekMask(2))
        assertEquals(1 shl 5, ClassroomApi.weekMask(6))
        assertEquals(1 shl 19, ClassroomApi.weekMask(20))
    }

    @Test
    fun `周次越界夹在 1 到 30 之间`() {
        assertEquals("0 周按第 1 周算", 1, ClassroomApi.weekMask(0))
        assertEquals("负数不产生负的掩码", 1, ClassroomApi.weekMask(-3))
        assertEquals("1 shl 31 会溢出成负数，夹在 30", 1 shl 29, ClassroomApi.weekMask(31))
        assertEquals(1 shl 29, ClassroomApi.weekMask(99))
    }

    @Test
    fun `节次掩码`() {
        assertEquals("上午 1-4 节", 0b1111, ClassroomApi.Part.AM.jcd)
        assertEquals("下午 5-8 节", 0b11110000, ClassroomApi.Part.PM.jcd)
        assertEquals("晚上 9-11 节", 0b11100000000, ClassroomApi.Part.NIGHT.jcd)
        assertEquals("全天 1-11 节", 0b11111111111, ClassroomApi.Part.ALL.jcd)
    }

    @Test
    fun `时段顺序与界面一致`() {
        assertEquals(
            listOf("上午", "下午", "晚上", "全天"),
            ClassroomApi.Part.entries.map { it.label },
        )
    }
}
