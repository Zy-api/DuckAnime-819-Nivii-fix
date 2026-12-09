package com.duck.acg.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AltRoute
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Hd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.duck.acg.data.MemberShip
import com.duck.acg.data.MemberTier
import com.duck.acg.data.PointStore
import com.duck.acg.data.User
import com.duck.acg.ui.Avatar
import com.duck.acg.ui.pressScaleClickable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// 会员卡片共享组件（设置页横幅 + 会员中心头部卡）。
//
// 配色按三档体系（重做视觉：对角金属渐变 + 右上光斑 + 钻石水印 + 细边框）：
// 无会员：石墨黑渐变 + 中性边框 + 锁图标
// VIP   ：深棕金金属渐变 + 金边框 + 金钻
// SVIP  ：黑金（近纯黑 + 亮金边框 / 金钻 / 金色光晕）

// 档位配色（渐变 / 边框 / 强调色 / 按钮文字色 / 钻石色 / 是否带光晕）。
private data class MemberPalette(
    val gradient: List<Color>,
    val border: Color,
    val accent: Color,
    val pillText: Color,
    val gemMain: Color?,
    val gemEdge: Color?,
    val glow: Boolean
)

private fun paletteOf(tier: MemberTier): MemberPalette = when (tier) {
    MemberTier.NONE -> MemberPalette(
        gradient = listOf(Color(0xFF35353A), Color(0xFF232326), Color(0xFF171719)),
        border = Color(0xFF48484D),
        accent = Color(0xFFE5E5EA),
        pillText = Color(0xFF1C1C1E),
        gemMain = null,
        gemEdge = null,
        glow = false
    )
    MemberTier.VIP -> MemberPalette(
        gradient = listOf(Color(0xFF51401F), Color(0xFF322719), Color(0xFF1F1910)),
        border = Color(0x8CD4AF37),
        accent = Color(0xFFEBC55C),
        pillText = Color(0xFF6B5312),
        gemMain = Color(0xFFD4AF37),
        gemEdge = Color(0xFFF8E89C),
        glow = false
    )
    MemberTier.SVIP -> MemberPalette(
        gradient = listOf(Color(0xFF1A1410), Color(0xFF0E0A06), Color(0xFF050403)),
        border = Color(0x8CD4AF37),
        accent = Color(0xFFE8C46A),
        pillText = Color(0xFF3A2E12),
        gemMain = Color(0xFFD4AF37),
        gemEdge = Color(0xFFFFE082),
        glow = true
    )
}

// 会员 UI 快照（订阅 [MemberShip.stateVersion]，状态变化自动刷新）。
data class MemberUiState(
    val active: Boolean,
    val tier: MemberTier,
    val trial: Boolean,
    val expiresAt: Long
)

@Composable
fun rememberMemberUiState(): MemberUiState {
    // 订阅状态版本号：任何会员状态变化（调试切换/激活/校验/退出）都触发重组
    val version = MemberShip.stateVersion.value
    return remember(version) {
        MemberUiState(
            active = MemberShip.isActive(),
            tier = MemberShip.effectiveTier(),
            trial = MemberShip.isTrialNow(),
            expiresAt = MemberShip.effectiveExpiresAt()
        )
    }
}

// 档位标题 + 状态副标题（无会员 / 永久有效 / 有效期至…）。
fun memberStatusTexts(s: MemberUiState): Pair<String, String> {
    val title = when {
        !s.active -> "无会员"
        else -> s.tier.displayName
    }
    val sub = when {
        !s.active -> "开通会员享无广告 超清画质 免费下载"
        s.trial -> {
            val leftMs = s.expiresAt - System.currentTimeMillis()
            val min = if (leftMs <= 0L) 0 else ((leftMs + 59_999L) / 60_000L).toInt()
            "体验剩余 ${min.coerceAtLeast(0)} 分钟"
        }
        s.expiresAt == 0L -> "永久有效"
        else -> "有效期至 " + SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            .format(Date(s.expiresAt))
    }
    return title to sub
}

// 卡片装饰：对角渐变 + 右上光斑 + 底部暗角 + 顶部高光线。
private fun DrawScope.drawCardDecor(palette: MemberPalette, glow: Boolean, sweep: Float = -1f) {
    // 主体对角渐变
    drawRect(
        brush = Brush.linearGradient(
            colors = palette.gradient,
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height)
        )
    )
    // 右上角柔光（SVIP 更亮）
    val glowAlpha = if (glow) 0.20f else 0.12f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.accent.copy(alpha = glowAlpha), Color.Transparent),
            center = Offset(size.width * 0.88f, -size.height * 0.10f),
            radius = size.width * 0.62f
        ),
        radius = size.width * 0.62f,
        center = Offset(size.width * 0.88f, -size.height * 0.10f)
    )
    // 左下暗角，压住底部避免发灰
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.20f)),
            startY = size.height * 0.40f,
            endY = size.height
        )
    )
    // 顶部一条极细高光
    drawLine(
        color = Color.White.copy(alpha = 0.10f),
        start = Offset(0f, 1f),
        end = Offset(size.width, 1f),
        strokeWidth = 2f
    )
    // 三号动漫同款 VIP 流光：一道斜向暖金高光循环从左扫到右。
    // sweep < 0 表示不播放（默认静态卡），由调用方传入动画进度。
    if (sweep >= 0f) {
        val band = size.width * 0.34f
        val x = -band + sweep * (size.width + band * 2f)
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0x12FFE9B0),
                    Color(0x3DFFE9B0),
                    Color(0x12FFE9B0),
                    Color.Transparent
                ),
                start = Offset(x, 0f),
                end = Offset(x + band, size.height * 0.4f)
            )
        )
    }
}

// 会员卡金色流光进度：0→1 无限循环，驱动卡面高光带与 V/VIP 字样上的流光。
// 对齐三号动漫 FlowLightView 的 LinearGradient + ValueAnimator 手感。
@Composable
private fun rememberGoldSweep(): State<Float> {
    val transition = rememberInfiniteTransition(label = "goldSweep")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "goldSweepValue"
    )
}

// 金色流光文字笔刷：暗金 → 亮金 → 近白高光 → 亮金 → 暗金，
// 随 sweep 平移，让 V{等级} / VIP 字样有一道光扫过去（三号动漫同款）。
@Composable
private fun goldFlowBrush(sweep: Float, spanDp: Dp): Brush {
    val span = with(LocalDensity.current) { spanDp.toPx() }
    val x = -span + sweep * (span * 3f)
    return Brush.linearGradient(
        colors = listOf(
            Color(0xFF9A6F2C),
            Color(0xFFE5C07B),
            Color(0xFFFFF7DC),
            Color(0xFFE5C07B),
            Color(0xFF9A6F2C)
        ),
        start = Offset(x - span * 0.5f, 0f),
        end = Offset(x + span * 0.5f, 0f)
    )
}

// 「尊享」标签（参考图风格：浅底圆角胶囊 + 深金/紫文字）。
// 放在档位名（VIP会员 / SVIP会员）之后。
@Composable
private fun PremiumBadge(
    text: String,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.White.copy(alpha = 0.92f))
            .padding(horizontal = 8.dp, vertical = 3.5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            letterSpacing = 1.sp,
            maxLines = 1
        )
    }
}
// 白胶囊按钮（文案色随档位）。
@Composable
private fun MemberPillButton(
    text: String,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.94f))
            .pressScaleClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

// 设置页顶部个人信息卡（三号动漫同款深色金卡 + VIP 流光）。
//
// 未登录：「未登录 / 点击登录」；已登录：昵称 / 查看个人信息
// 右上角：大号 V{成长等级} 金色流光字（三号动漫 tv_watch_level 同款，不再显示档位名）
// 中部：金色 VIP 徽章 + 「免广告 · 同步云端 · 会员标识」（按要求不加到期时间）
// 底部三栏：会员中心 / 每日签到 / 邀请好友
@Composable
fun ProfileHeaderCard(
    user: User?,
    avatarUri: String?,
    onOpenProfile: () -> Unit,
    // 免登录未登录时点击卡片 → 直接进登录页（而不是「个人信息」页）
    onLogin: () -> Unit = {},
    onOpenMemberCenter: () -> Unit,
    onOpenCheckIn: () -> Unit,
    onInvite: () -> Unit
) {
    val pVersion = PointStore.stateVersion.value
    val level = remember(pVersion) { PointStore.growthLevel() }
    val progress = remember(pVersion) { PointStore.growthProgress() }
    // 距下一级还剩多少百分比（参考图是「距 V1 99%」，表示还差 99%）
    val remainPct = remember(pVersion) { (100 - (progress.coerceIn(0f, 1f) * 100).toInt()).coerceIn(0, 100) }

    val loggedIn = user != null
    val titleText = user?.nickname ?: "未登录"
    val subText = if (loggedIn) "查看个人信息" else "点击登录"

    // 三号动漫同款配流光：卡面一道斜向暖金高光循环扫过，
    // V{等级} 与 VIP 字样上另有一道流光（在 draw 阶段读取，不触发整卡重组）。
    val sweep = rememberGoldSweep()
    val goldSoft = Color(0xFFB8A47C)
    val goldHint = Color(0x99E5C07B)
    val goldLine = Color(0x33E5C07B)
    val goldCard = MemberPalette(
        gradient = listOf(Color(0xFF050504), Color(0xFF12100E), Color(0xFF221A12)),
        border = goldLine,
        accent = Color(0xFFE5C07B),
        pillText = Color(0xFF3A2E12),
        gemMain = null,
        gemEdge = null,
        glow = true
    )

    // 圆角与「推荐」按钮一致（5dp）
    val cardShape = RoundedCornerShape(5.dp)

    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(cardShape)
            // 大卡片背景不播放扫光动画（用户要求）：只留静态渐变+光晕；
            // 流光只作用在 V{等级} 与 VIP 文字上（见下方 GoldFlowText）。
            .drawBehind { drawCardDecor(goldCard, true) }
            .border(0.7.dp, goldLine, cardShape)
            .padding(start = 14.dp, top = 14.dp, end = 14.dp, bottom = 10.dp)
    ) {
        // 第一行：头像 | 昵称副标题 | 右侧大号 V{等级} 流光金字
        // 点击入口：只有「成长值」上方这一整行（头像那部分）可进个人信息页；
        // 「成长值」三个字本身不可点（用户指定）。
        Row(
            modifier = Modifier.pressScaleClickable(
                onClick = { if (user == null) onLogin() else onOpenProfile() }
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(uri = avatarUri, size = 56.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subText,
                    fontSize = 13.sp,
                    color = goldSoft,
                    maxLines = 1
                )
            }
            // 三号动漫 V0 同款：40sp 斜体、金色、带一道流光扫过；显示成长等级 V0/V1/…
            GoldFlowText(
                text = "V$level",
                // 三号动漫 tv_watch_level：40dp、@font/hijack、金色、letterSpacing 0.02
                sweep = sweep,
                fontSize = 40.sp,
                spanDp = 130.dp,
                letterSpacing = 0.8.sp
            )
        }

        Spacer(Modifier.height(10.dp))

        // 成长值行：纯展示，不可点击（入口在上方头像那一行）
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "成长值",
                fontSize = 12.sp,
                color = goldHint
            )
            Spacer(Modifier.weight(1f))
            Text("距 V${level + 1}  ${remainPct}%", fontSize = 12.sp, color = goldHint)
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(2.5.dp))
                .background(Color(0x33E5C07B))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .height(5.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF8A6524), Color(0xFFF0DCA0))
                        )
                    )
            )
        }

        Spacer(Modifier.height(10.dp))

        // 金色 VIP 徽章 + 权益文案（三号动漫同款；按要求不加到期时间）
        Row(verticalAlignment = Alignment.CenterVertically) {
            GoldFlowText(
                text = "VIP",
                sweep = sweep,
                fontSize = 19.sp,
                spanDp = 72.dp,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "免广告 · 同步云端 · 会员标识",
                fontSize = 11.sp,
                color = goldSoft,
                maxLines = 1
            )
        }

        Spacer(Modifier.height(6.dp))

        // 金色分隔线
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp)
                .background(goldLine)
        )

        // 底部三栏入口
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 5.dp)
        ) {
            ProfileEntry(
                title = "会员中心",
                sub = "查看会员状态",
                modifier = Modifier.weight(1f),
                onClick = onOpenMemberCenter,
                dark = true
            )
            Box(
                modifier = Modifier
                    .width(0.5.dp)
                    .height(38.dp)
                    .background(goldLine)
            )
            ProfileEntry(
                title = "每日签到",
                sub = "签到领积分",
                modifier = Modifier.weight(1f),
                onClick = onOpenCheckIn,
                dark = true
            )
            Box(
                modifier = Modifier
                    .width(0.5.dp)
                    .height(38.dp)
                    .background(goldLine)
            )
            ProfileEntry(
                title = "邀请好友",
                sub = "一起赚积分",
                modifier = Modifier.weight(1f),
                onClick = onInvite,
                dark = true
            )
        }
    }
}

// 带流光扫过的金色文字（三号动漫 V0 / VIP 徽章同款）。
@Composable
private fun GoldFlowText(
    text: String,
    sweep: State<Float>,
    fontSize: androidx.compose.ui.unit.TextUnit,
    spanDp: Dp,
    letterSpacing: androidx.compose.ui.unit.TextUnit = 0.sp
) {
    val brush = goldFlowBrush(sweep.value, spanDp)
    // 三号动漫原版：V等级(tv_watch_level)/VIP徽章(tv_vip_badge) 都是
    // @font/hijack（Hi Jack），非斜体、不加粗，仅靠金色+流光出效果。
    Text(
        text = text,
        // 三号动漫 tv_watch_level/tv_vip_badge 用 @font/hijack（Hi Jack）。
        // fontFamily 直接作为 Text 参数传，避免被 style 覆盖而不生效。
        fontFamily = FontFamily(Font(com.duck.acg.R.font.hijack)),
        style = TextStyle(
            brush = brush,
            fontSize = fontSize,
            letterSpacing = letterSpacing
        ),
        maxLines = 1
    )
}

// 顶部卡片底部三栏里的单个入口。
@Composable
private fun ProfileEntry(
    title: String,
    sub: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    dark: Boolean = false
) {
    Column(
        modifier = modifier
            .pressScaleClickable(onClick = onClick)
            .padding(top = 1.dp, bottom = 0.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (dark) Color(0xFFF5E6C8) else Color(0xFF1C1C1E)
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = sub,
            fontSize = 11.sp,
            color = if (dark) Color(0xFFC9A86A) else Color(0xFF8E8E93)
        )
    }
}

// 设置页会员横幅卡（头像下方、通用设置上方）。
// 会员 / 非会员都显示；按钮居中。
@Composable
fun MemberBannerCard(onOpenMemberCenter: () -> Unit) {
    val s = rememberMemberUiState()
    val (title, sub) = memberStatusTexts(s)
    val palette = paletteOf(s.tier)
    // 圆角与「推荐」按钮一致（5dp）
    val shape = RoundedCornerShape(5.dp)

    Box(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(shape)
            .drawBehind { drawCardDecor(palette, palette.glow) }
            .border(1.dp, palette.border, shape)
            .padding(horizontal = 16.dp, vertical = 15.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!s.active) {
                    // 无会员：左侧锁图标
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                }
                // 档位标题
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    letterSpacing = 0.6.sp
                )
                // 会员：档位名后加「尊享」标签
                if (s.active) {
                    Spacer(Modifier.width(9.dp))
                    PremiumBadge(text = "尊享", textColor = palette.pillText)
                }
                Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(9.dp))
            // 横排整行文案
            Text(
                text = sub,
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(12.dp))
            // 白胶囊按钮（居中）
            MemberPillButton(
                text = if (s.active) "会员中心" else "立即开通",
                textColor = palette.pillText,
                onClick = onOpenMemberCenter,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

// 会员中心顶部卡片。
//
// 按用户要求：
// - 不再显示昵称，只显示 VIP 档位 + 到期时间，且紧挨头像；
// - 续费按钮不放在卡片上；
// - 「立即开通」按钮放在卡片右侧、垂直居中（仅非会员显示）。
@Composable
fun MemberCenterHeaderCard(
    avatarUri: String?,
    onOpenBuy: () -> Unit
) {
    val s = rememberMemberUiState()
    val palette = paletteOf(s.tier)
    // 圆角与「推荐」按钮一致（5dp）
    val shape = RoundedCornerShape(5.dp)

    val tierLabel = when {
        !s.active -> "未开通会员"
        else -> s.tier.displayName
    }
    val expireText = when {
        !s.active -> "开通解锁 4K · 免广告 · 不限速"
        s.trial -> memberStatusTexts(s).second
        s.expiresAt == 0L -> "永久有效"
        else -> "有效期至 " + SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            .format(Date(s.expiresAt))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .drawBehind { drawCardDecor(palette, palette.glow) }
            .border(1.dp, palette.border, shape)
            .padding(horizontal = 18.dp, vertical = 19.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 头像：直接显示，不加外圈白框
            Avatar(uri = avatarUri, size = 54.dp)

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = tierLabel,
                        fontSize = if (s.active) 21.sp else 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent,
                        letterSpacing = if (s.active) 1.4.sp else 0.sp,
                        maxLines = 1
                    )
                    // 会员：档位名后加「尊享」标签
                    if (s.active) {
                        Spacer(Modifier.width(9.dp))
                        PremiumBadge(text = "尊享", textColor = palette.pillText)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = expireText,
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.64f),
                    maxLines = 2,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

// ============ 「我的专属特权」四个权益图标 ============

// 权益图标字形（自绘改线性图标，简约无底框）。
enum class PrivilegeGlyph { AD_FREE, HD, ROUTE, DOWNLOAD }

// 单个权益图标：纯线性图标，不加底色块、不加圆环。
// 解锁 = 深黑；未解锁 = 浅灰。
@Composable
fun PrivilegeGlyphIcon(
    glyph: PrivilegeGlyph,
    unlocked: Boolean,
    modifier: Modifier = Modifier
) {
    val tint = if (unlocked) Color(0xFF1C1C1E) else Color(0xFFC7C7CC)
    Icon(
        imageVector = when (glyph) {
            PrivilegeGlyph.AD_FREE -> Icons.Outlined.Block
            PrivilegeGlyph.HD -> Icons.Outlined.Hd
            PrivilegeGlyph.ROUTE -> Icons.AutoMirrored.Outlined.AltRoute
            PrivilegeGlyph.DOWNLOAD -> Icons.Outlined.Bolt
        },
        contentDescription = null,
        tint = tint,
        modifier = modifier
    )
}

// 权益图标容器（保持原调用名，去掉外框与角标）。
@Composable
fun PrivilegeIconBox(
    glyph: PrivilegeGlyph,
    unlocked: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(36.dp),
        contentAlignment = Alignment.Center
    ) {
        PrivilegeGlyphIcon(
            glyph = glyph,
            unlocked = unlocked,
            modifier = Modifier.size(26.dp)
        )
    }
}
