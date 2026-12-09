package com.duck.acg

import com.duck.acg.data.MediaKind
import com.duck.acg.data.MediaSourceKind
import org.junit.Assert.assertEquals
import org.junit.Test

// 【C2】下载源类型判定的纯 JVM 单元测试（BT/磁力已彻底移除，不该再被识别）。
class MediaSourceKindTest {

    // ---- of(url) ----
    @Test fun httpIsDirect() = assertEquals(MediaKind.DIRECT, MediaSourceKind.of("http://example.com/a.mp4"))
    @Test fun httpsIsDirect() = assertEquals(MediaKind.DIRECT, MediaSourceKind.of("https://example.com/a.mp4"))
    @Test fun m3u8IsHls() = assertEquals(MediaKind.HLS, MediaSourceKind.of("https://example.com/index.m3u8"))
    @Test fun m3uIsHls() = assertEquals(MediaKind.HLS, MediaSourceKind.of("https://example.com/live.m3u"))
    @Test fun m3u8WithQueryIsHls() = assertEquals(MediaKind.HLS, MediaSourceKind.of("https://e.com/i.m3u8?token=abc"))
    @Test fun m3u8WithFragmentIsHls() = assertEquals(MediaKind.HLS, MediaSourceKind.of("https://e.com/i.m3u8#seg"))
    @Test fun contentUriIsLocal() = assertEquals(MediaKind.LOCAL, MediaSourceKind.of("content://media/external/1"))
    @Test fun fileUriIsLocal() = assertEquals(MediaKind.LOCAL, MediaSourceKind.of("file:///sdcard/a.mp4"))
    @Test fun magnetIsNotBtAnymore() = assertEquals(MediaKind.LOCAL, MediaSourceKind.of("magnet:?xt=urn:btih:abc"))
    @Test fun unknownSchemeIsLocal() = assertEquals(MediaKind.LOCAL, MediaSourceKind.of("ftp://example.com/a"))
    @Test fun upperCaseExtensionIsHls() = assertEquals(MediaKind.HLS, MediaSourceKind.of("https://e.com/A.M3U8"))

    // ---- parse(kind) ----
    @Test fun parseHls() = assertEquals(MediaKind.HLS, MediaSourceKind.parse("HLS"))
    @Test fun parseLocal() = assertEquals(MediaKind.LOCAL, MediaSourceKind.parse("LOCAL"))
    @Test fun parseDirect() = assertEquals(MediaKind.DIRECT, MediaSourceKind.parse("DIRECT"))
    @Test fun parseUnknownFallsBackToDirect() = assertEquals(MediaKind.DIRECT, MediaSourceKind.parse("SOMETHING"))
    @Test fun parseNullFallsBackToDirect() = assertEquals(MediaKind.DIRECT, MediaSourceKind.parse(null))
    @Test fun parseLegacyBtFallsBackToDirect() = assertEquals(MediaKind.DIRECT, MediaSourceKind.parse("BT"))
}
