package com.zhenxiang.superimage.home

import android.app.ActivityManager
import android.content.Context
import android.graphics.BitmapFactory
import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.zhenxiang.superimage.R
import com.zhenxiang.superimage.ui.mono.*
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

@Composable
fun CerolynnHubTopBar(
    headerConfig: HomeHeaderConfig,
    onRefreshClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            if (!headerConfig.customLogoPath.isNullOrBlank() && File(headerConfig.customLogoPath).exists()) {
                AsyncImage(
                    model = File(headerConfig.customLogoPath),
                    contentDescription = "Logo Kustom",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.ic_cerolynn_mark),
                    contentDescription = "Logo Cerolynn AI",
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = headerConfig.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.2.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = headerConfig.subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        IconButton(onClick = onRefreshClick, modifier = Modifier.size(36.dp)) {
            Icon(
                painter = painterResource(id = R.drawable.ic_cerolynn_reload),
                contentDescription = "Refresh Beranda",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(onClick = onSettingsClick, modifier = Modifier.size(36.dp)) {
            Icon(
                painter = painterResource(id = R.drawable.ic_cerolynn_setting),
                contentDescription = "Pengaturan",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
fun CategoryBubbleChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.cerolynnInteractiveSink(sinkScale = 0.93f, delayBeforeActionMs = 45L, onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
fun GridFeatureSquareCard(
    feature: FeatureCardItem,
    frameStyle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onOpenGearSettings: () -> Unit
) {
    val isCyberBorder = frameStyle != "Polos"
    val borderStroke = if (isCyberBorder) BorderStroke(1.dp, feature.accentColor.copy(alpha = 0.34f)) else null

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = borderStroke,
        tonalElevation = if (isCyberBorder) 1.dp else 4.dp,
        shadowElevation = if (isCyberBorder) 0.dp else 6.dp,
        modifier = modifier.cerolynnInteractiveSink(sinkScale = 0.94f, delayBeforeActionMs = 80L, onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(feature.accentColor.copy(alpha = 0.24f), MaterialTheme.colorScheme.surfaceVariant)
                        )
                    )
            ) {
                if (!feature.customCoverPath.isNullOrBlank() && File(feature.customCoverPath).exists()) {
                    AsyncImage(
                        model = File(feature.customCoverPath),
                        contentDescription = feature.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    FeatureArtIllustration(feature = feature, modifier = Modifier.fillMaxSize())
                }

                if (feature.tagText.isNotBlank() && !feature.tagText.equals("Tidak Ada", ignoreCase = true)) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xCC0D1015),
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                    ) {
                        Text(
                            text = feature.tagText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = feature.accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color(0xCC0D1015),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(28.dp)
                        .cerolynnInteractiveSink(sinkScale = 0.88f, delayBeforeActionMs = 50L, onClick = onOpenGearSettings)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_cerolynn_setting),
                            contentDescription = "Atur Kartu",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(text = feature.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(3.dp))
            Text(text = feature.subtitle, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun LiveSystemReactorBanner(headerConfig: HomeHeaderConfig, onBannerClick: () -> Unit) {
    val context = LocalContext.current
    var ramText by remember { mutableStateOf("RAM: -- / -- GB") }
    var storageText by remember { mutableStateOf("Storage: -- / -- GB") }

    LaunchedEffect(Unit) {
        while (true) {
            val actManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            actManager.getMemoryInfo(memInfo)
            val totalRamGb = memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)
            val usedRamGb = (memInfo.totalMem - memInfo.availMem) / (1024.0 * 1024.0 * 1024.0)
            ramText = String.format(Locale.US, "RAM %.1f/%.1f GB", usedRamGb, totalRamGb)

            val stat = StatFs(Environment.getDataDirectory().path)
            val totalStorageGb = (stat.blockCountLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
            val freeStorageGb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
            storageText = String.format(Locale.US, "Storage %.0f/%.0f GB", totalStorageGb - freeStorageGb, totalStorageGb)
            delay(1000L)
        }
    }

    val adaptiveBorderColor = remember(headerConfig.bannerUri) {
        val path = headerConfig.bannerUri
        if (!path.isNullOrBlank() && File(path).exists()) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 16 }
                val bmp = BitmapFactory.decodeFile(path, opts)
                if (bmp != null) {
                    val pixel = bmp.getPixel(bmp.width / 2, bmp.height / 2)
                    bmp.recycle()
                    Color(pixel).copy(alpha = 0.85f)
                } else Color(0xFF70A5FF)
            }.getOrDefault(Color(0xFF70A5FF))
        } else Color(0xFF70A5FF)
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, adaptiveBorderColor.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(146.dp)
            .cerolynnInteractiveSink(sinkScale = 0.96f, delayBeforeActionMs = 70L, onClick = onBannerClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!headerConfig.bannerUri.isNullOrBlank() && File(headerConfig.bannerUri).exists()) {
                AsyncImage(model = File(headerConfig.bannerUri), contentDescription = "Banner System", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(brush = Brush.linearGradient(colors = listOf(Color(0xFF0E1626), Color(0xFF1A2942), Color(0xFF0C121D))))
                    drawCircle(color = Color(0xFF70A5FF).copy(alpha = 0.22f), radius = size.minDimension * 0.65f, center = Offset(size.width * 0.78f, size.height * 0.35f))
                }
            }
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(colors = listOf(Color.Black.copy(alpha = 0.42f), Color.Transparent, Color.Black.copy(alpha = 0.68f)))
                )
            )
            Surface(shape = CircleShape, color = Color(0xAA0A0D12), modifier = Modifier.align(Alignment.TopStart).padding(12.dp)) {
                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF4ADE80)))
                    Text(text = "ONLINE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp, fontSize = 10.sp), color = Color.White)
                }
            }
            Row(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = CircleShape, color = Color(0xB30A0D12)) {
                    Text(text = ramText, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), color = Color(0xFFA8C7FA), modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
                Surface(shape = CircleShape, color = Color(0xB30A0D12)) {
                    Text(text = storageText, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), color = Color(0xFFE2E8F0), modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun FeatureArtIllustration(feature: FeatureCardItem, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height; val c1 = feature.accentColor
        drawCircle(color = c1.copy(alpha = 0.25f), radius = w * 0.34f, center = Offset(w * 0.5f, h * 0.5f))
        drawCircle(color = c1.copy(alpha = 0.48f), radius = w * 0.20f, center = Offset(w * 0.5f, h * 0.5f))
        drawLine(color = Color.White.copy(alpha = 0.65f), start = Offset(w * 0.5f, 0f), end = Offset(w * 0.5f, h), strokeWidth = 1.5.dp.toPx())
        if (feature.id == "bg_remover") {
            drawRect(color = Color.White.copy(alpha = 0.35f), topLeft = Offset(w * 0.26f, h * 0.26f), size = androidx.compose.ui.geometry.Size(w * 0.48f, h * 0.48f), style = Stroke(width = 2.dp.toPx()))
        }
    }
}
