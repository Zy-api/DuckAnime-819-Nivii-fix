package com.duck.acg.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.Workspaces
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import com.duck.acg.AppViewModel
import com.duck.acg.data.Category
import com.duck.acg.data.ResourceItem
import com.duck.acg.ui.AppDialog
import com.duck.acg.ui.AppRowCard
import com.duck.acg.ui.AppText
import com.duck.acg.ui.AppTextField
import com.duck.acg.ui.CenteredTopBar
import com.duck.acg.ui.ChipCorner
import com.duck.acg.ui.ThemedButton
import com.duck.acg.ui.ThemedOutlinedButton
import com.duck.acg.ui.formatDate
import com.duck.acg.ui.formatFileSize
import com.duck.acg.ui.pressScaleClickable
import com.duck.acg.ui.theme.EmphasizedWeight
import com.duck.acg.ui.theme.PageGray

fun resourceIcon(mimeType: String): ImageVector = when {
    mimeType.startsWith("image/") -> Icons.Rounded.Image
    mimeType.startsWith("video/") -> Icons.Rounded.Movie
    mimeType.startsWith("audio/") -> Icons.Rounded.MusicNote
    else -> Icons.Rounded.Description
}

@Composable
fun ResourceRow(
    resource: ResourceItem,
    categoryName: String,
    favorite: Boolean,
    onToggleFavorite: () -> Unit,
    onDownload: () -> Unit,
    onClick: () -> Unit
) {
    AppRowCard(
        modifier = Modifier
            .fillMaxWidth()
            .pressScaleClickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = resourceIcon(resource.mimeType),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = resource.title,
                    size = 17f,
                    weight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                AppText(
                    text = "${formatFileSize(resource.fileSize)} · $categoryName",
                    size = 13f,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                AppText(
                    text = "${resource.uploaderName} · ${formatDate(resource.createdAt)}",
                    size = 12f,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = if (favorite) "取消收藏" else "收藏",
                    tint = if (favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDownload) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = "下载",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun CategoryChips(
    categories: List<Category>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        item {
            FilterChip(
                selected = selectedId == null,
                onClick = { onSelect(null) },
                label = { Text("全部", fontWeight = EmphasizedWeight) },
                leadingIcon = if (selectedId == null) {
                    { Icon(Icons.Rounded.Android, contentDescription = null, modifier = Modifier.size(16.dp)) }
                } else null,
                shape = RoundedCornerShape(ChipCorner),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
        items(categories, key = { it.id }) { category ->
            val selected = selectedId == category.id
            FilterChip(
                selected = selected,
                onClick = { onSelect(category.id) },
                label = { Text(category.name, fontWeight = EmphasizedWeight) },
                leadingIcon = {
                    Icon(
                        imageVector = if (category.kind == "PC") Icons.Rounded.Computer else Icons.Rounded.Android,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                shape = RoundedCornerShape(ChipCorner),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    }
}

@Composable
fun HomeScreen(
    vm: AppViewModel,
    onOpenResource: (ResourceItem) -> Unit,
) {
    val resources by vm.resources.collectAsState()
    val categories by vm.categories.collectAsState()
    val favorites by vm.favorites.collectAsState()
    var linkInput by remember { mutableStateOf("") }
    val categoryNames = remember(categories) { categories.associate { it.id to it.name } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            // 资源页底色 → 浅灰
            .background(PageGray)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // 页面在导航栏第 3 格「资源」：标题跟随格子名，别再叫「首页」
        CenteredTopBar(title = "资源")
        Spacer(Modifier.height(8.dp))

        AppRowCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = MaterialTheme.shapes.extraLarge
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                AppText(
                    text = "直链下载",
                    size = 16f,
                    weight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                AppText(
                    text = "粘贴 http 或 https 直链，按当前网速全速下载",
                    size = 13f,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                AppTextField(
                    value = linkInput,
                    onValueChange = { linkInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = "请粘贴分享链接",
                    singleLine = true
                )
                Spacer(Modifier.height(12.dp))
                ThemedButton(
                    onClick = {
                        vm.enqueueDirectLink(linkInput)
                        linkInput = ""
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    AppText(text = "开始下载", size = 15f, color = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }

        if (resources.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(resources, key = { it.id }) { item ->
                    ResourceRow(
                        resource = item,
                        categoryName = categoryNames[item.categoryId] ?: "未分类",
                        favorite = favorites.any { it.resourceId == item.id },
                        onToggleFavorite = { vm.toggleFavorite(item.id) },
                        onDownload = { vm.enqueueDownload(item) },
                        onClick = { onOpenResource(item) }
                    )
                }
            }
        }
    }
}
