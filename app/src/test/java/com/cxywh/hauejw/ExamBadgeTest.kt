package com.cxywh.hauejw

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/**
 * 考试卡片右上角天数角标的纯逻辑测试。
 *
 * 这里的「今天」不是写死的常量，而是 `LocalDate.now()`——所以用例都用「今天 + N 天」拼时间字段，
 * 怎么跑都不会因为跨天/跨月而过期。锁的是三件事：
 *  - 时间字段里那串日期怎么捞出来（`2024-01-16(14:30-16:30)` → 2024-01-16）
 *  - 捞不出来就不挂角标（返回 null），不要瞎猜成 0 天
 *  - 角标文案的边界：未来是「还有 N 天」、当天是「今天」、考过是「已考」
 */
class ExamBadgeTest {

    private fun timeOf(d: LocalDate) = "${d.year}-%02d-%02d(09:00-11:00)".format(d.monthValue, d.dayOfMonth)

    @Test
    fun `完整时间字段里取出考试日期`() {
        val d = LocalDate.now().plusDays(5)
        assertEquals(5L, examDaysLeft(timeOf(d)))
    }

    @Test
    fun `月日不补零也能解析`() {
        val d = LocalDate.now().plusDays(2)
        val s = "${d.year}-${d.monthValue}-${d.dayOfMonth}"
        assertEquals(2L, examDaysLeft(s))
    }

    @Test
    fun `没有日期只给了文字说明就不挂角标`() {
        assertNull(examDaysLeft(""))
        assertNull(examDaysLeft("待学校公布"))
        assertNull(examDaysLeft("第 12 周 周三"))
    }

    @Test
    fun `不存在的日期不崩，按没有处理`() {
        assertNull(examDaysLeft("2027-02-30"))
        assertNull(examDaysLeft("2027-13-01"))
    }

    @Test
    fun `角标文案按天数分档`() {
        assertEquals("还有 30 天", examBadgeText(30))
        assertEquals("还有 1 天", examBadgeText(1))
        assertEquals("今天", examBadgeText(0))
        assertEquals("已考", examBadgeText(-1))
        assertEquals("已考", examBadgeText(-700))
    }
}
