package com.duck.acg.ui

// 【C2】从 Components.kt 拆出的纯 Kotlin 格式化工具（无 Compose / Android 依赖），
// 可在纯 JVM 单元测试中直接加载验证。

fun formatFileSize(bytes: Long): String {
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
