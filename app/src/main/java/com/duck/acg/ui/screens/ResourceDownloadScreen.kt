package com.duck.acg.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duck.acg.data.kazumi.PlayEpisode
import com.duck.acg.ui.AppText
import com.duck.acg.ui.BackTopBar
import com.duck.acg.ui.pressScaleClickable
import com.duck.acg.ui.theme.SanNumberFontFamily

// 三号动漫同款集数按钮配色（照抄 item_video_index_layout.xml + bg_episode_normal/selected）：
// 蓝字 #0367FC、浅灰底 #F3F3F3、深蓝描边 #2050CC、选中浅蓝底 #E8F0FF。
private val ResEpisodeBlue = Color(0xFF0367FC)
private val ResEpisodeBlueDeep = Color(0xFF2050CC)
private val ResEpisodeIdleBg = Color(0xFFF3F3F3)
private val ResEpisodeSelBg = Color(0xFFE8F0FF)

/**
 * 资源下载页（独立全屏页面，替代原下载弹窗）。
 * - 顶部 BackTopBar「资源下载」：蓝色返回按钮，与 App 其它页面一致；statusBars padding 与消息管理页同款。
 * - 4 列集数网格（复用播放页选集同款配色），点集数**直接加入下载列表**并提示。
 * - 已在下载列表里的集显示右上角绿色小勾角标。
 * - 底部双按钮：左「缓存全部」（白底灰描边，照抄更新弹窗「暂不更新」）、
 *   右「查看缓存列表」（黑底白字圆角 5dp，照抄「立即更新」+ 推荐按钮圆角）。
 */
@Composable
fun ResourceDownloadScreen(
    episodes: List<PlayEpisode>,
    cachedEpisodes: Set<Int>,
    onAddEpisode: (Int) -> Unit,
    onCacheAll: () -> Unit,
    onBack: () -> Unit,
    onViewCacheList: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        BackTopBar(title = "资源下载", onBack = onBack, background = Color.White)

        // 集数网格（全部显示，可滚动）
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            val columns = 4
            val rows = (episodes.size + columns - 1) / columns
            repeat(rows) { r ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                ) {
                    repeat(columns) { c ->
                        val i = r * columns + c
                        if (i < episodes.size) {
                            val ep = episodes[i]
                            ResourceEpisodeCell(
                                text = formatEpisodeName(ep.name),
                                cached = i in cachedEpisodes,
                                modifier = Modifier.weight(1f),
                                onClick = { onAddEpisode(i) }
                            )
                            Spacer(Modifier.width(10.dp))
                        } else {
                            Spacer(Modifier.weight(1f))
                            Spacer(Modifier.width(10.dp))
                        }
                    }
                }
            }
        }

        // 底部双按钮（整体上移一点，避免贴底/被系统手势条挡住）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        ) {
            // 缓存全部：白底 + 灰描边，圆角 5dp 与推荐按钮一致
            ResDialogButton(
                label = "缓存全部",
                filled = false,
                modifier = Modifier.weight(1f),
                onClick = onCacheAll
            )
            Spacer(Modifier.width(12.dp))
            // 缓存列表：黑底白字 + 5dp 圆角（与推荐按钮一致），照抄「立即更新」按钮
            ResDialogButton(
                label = "缓存列表",
                filled = true,
                modifier = Modifier.weight(1f),
                onClick = onViewCacheList
            )
        }
    }
}

// 照抄「发现新版本」弹窗 UpdateDialogButton：filled=黑底白字（圆角 5dp 与推荐按钮一致），
// 非 filled=白底灰描边。
@Composable
private fun ResDialogButton(
    label: String,
    filled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(5.dp)
    Box(
        modifier = modifier
            .height(46.dp)
            .then(
                if (filled) {
                    Modifier.background(Color(0xFF1C1C1E), shape)
                } else {
                    Modifier
                        .background(Color.White, shape)
                        .border(1.dp, Color(0xFFC7C7CC), shape)
                }
            )
            .pressScaleClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = if (filled) Color.White else Color(0xFF3A3A3C)
        )
    }
}

@Composable
private fun ResourceEpisodeCell(
    text: String,
    cached: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    // 照抄三号动漫集数按钮：未下载=浅灰底 + 蓝字；已下载=浅蓝底 + 深蓝描边 + 蓝字。
    val bg by animateColorAsState(
        targetValue = if (cached) ResEpisodeSelBg else ResEpisodeIdleBg,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "resEpBg"
    )
    // 照抄三号动漫 bg_episode_normal：小圆角(近方)的浅灰长方形、细描边。
    val shape = RoundedCornerShape(2.dp)
    Box(
        modifier = modifier
            // 长方形：宽由 4 列等分、高压到 46dp → 明显宽 > 高；小圆角更方。
            .height(46.dp)
            .clip(shape)
            .background(bg)
            .then(
                if (cached) Modifier.border(1.5.dp, ResEpisodeBlueDeep, shape)
                else Modifier.border(1.dp, ResEpisodeIdleBg, shape)
            )
            .pressScaleClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            // 状态字紧贴数字：负间距 + 压缩行高，避免 Compose Text 默认行距把两行撑开。
            verticalArrangement = Arrangement.spacedBy((-3).dp)
        ) {
            // 集数数字：三号动漫数字字体 + Normal 字重（防合成粗体歪斜）；
            // 下载页数字为黑色（照抄 @color/black），未下载也是黑色。
            Text(
                text = text,
                fontFamily = SanNumberFontFamily,
                fontSize = 14.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Normal,
                color = Color.Black,
                maxLines = 1
            )
            // 数字下方状态：未下载 / 已下载（三号动漫 10sp #888888，紧贴数字）。
            Text(
                text = if (cached) "已下载" else "未下载",
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Normal,
                color = if (cached) ResEpisodeBlueDeep else Color(0xFF888888),
                maxLines = 1
            )
        }
    }
}
