package com.duck.acg

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

// 【C2】文件大小格式化的纯 JVM 单元测试。
// formatFileSize 用 String.format("%.1f") 依赖默认 Locale，
// 这里在测试内部临时切到 Locale.US 保证断言稳定（与被测函数同口径）。
class FormatUtilsTest {

    private fun withUS(block: () -> String): String {
        val prev = Locale.getDefault()
        return try {
            Locale.setDefault(Locale.US)
            block()
        } finally {
            Locale.setDefault(prev)
        }
    }

    private fun expected(bytes: Long): String {
        if (bytes <= 0) return "未知大小"
        val units = listOf("B", "KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var idx = 0
        while (value >= 1024 && idx < units.lastIndex) {
            value /= 1024
            idx++
        }
        return if (idx == 0) "${bytes} B" else String.format("%.1f %s", value, units[idx])
    }

    private fun assertFormatted(bytes: Long) {
        assertEquals(expected(bytes), withUS { com.duck.acg.ui.formatFileSize(bytes) })
    }

    @Test fun zero() = assertFormatted(0L)
    @Test fun negative() = assertFormatted(-1L)
    @Test fun oneByte() = assertFormatted(1L)
    @Test fun bytes999() = assertFormatted(999L)
    @Test fun bytes1023() = assertFormatted(1023L)
    @Test fun oneKB() = assertFormatted(1024L)
    @Test fun oneAndHalfKB() = assertFormatted(1536L)
    @Test fun oneMB() = assertFormatted(1024L * 1024)
    @Test fun oneAndHalfMB() = assertFormatted(1536L * 1024)
    @Test fun tenMB() = assertFormatted(10L * 1024 * 1024)
    @Test fun hundredMB() = assertFormatted(100L * 1024 * 1024)
    @Test fun oneGB() = assertFormatted(1024L * 1024 * 1024)
    @Test fun twoGB() = assertFormatted(2L * 1024 * 1024 * 1024)
    @Test fun oneTB() = assertFormatted(1024L * 1024 * 1024 * 1024)
    @Test fun bigTB() = assertFormatted(5L * 1024 * 1024 * 1024 * 1024)
    @Test fun oddBytes() = assertFormatted(12345L)
    @Test fun oddKB() = assertFormatted(123456L)
    @Test fun oddMB() = assertFormatted(12345678L)
    @Test fun oddGB() = assertFormatted(1234567890L)
    @Test fun boundaryJustBelowKB() = assertFormatted(1023L)
    @Test fun boundaryAtKB() = assertFormatted(1024L)
    @Test fun boundaryJustBelowMB() = assertFormatted(1024L * 1024 - 1)
    @Test fun boundaryAtMB() = assertFormatted(1024L * 1024)
    @Test fun boundaryAtGB() = assertFormatted(1024L * 1024 * 1024)
    @Test fun maxLong() = assertFormatted(Long.MAX_VALUE)
}
