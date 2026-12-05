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
fun CerolynnHubTopBar(headerConfig: HomeHeaderConfig, onRefreshClick: () -> Unit, onSettingsClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            if (!headerConfig.customLogoPath.isNullOrBlank() && File(headerConfig.customLogoPath).exists()) {
                AsyncImage(model = File(headerConfig.customLogoPath), contentDescription = "Logo", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Image(painter = painterResource(id = R.drawable.ic_cerolynn_mark), contentDescription = "Logo", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(headerConfig.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(headerConfig.subtitle, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onRefreshClick, modifier = Modifier.size(36.dp)) {
            Image(painter = painterResource(id = R.drawable.ic_cerolynn_reload), contentDescription = "Refresh", contentScale = ContentScale.Crop, modifier = Modifier.size(24.dp).clip(CircleShape))
        }
        IconButton(onClick = onSettingsClick, modifier = Modifier.size(36.dp)) {
            Image(painter = painterResource(id = R.drawable.ic_cerolynn_setting), contentDescription = "Pengaturan", contentScale = ContentScale.Crop, modifier = Modifier.size(24.dp).clip(CircleShape))
        }
    }
}

@Composable
fun CategoryBubbleChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
        modifier = Modifier.clip(CircleShape).cerolynnInteractiveSink(0.93f, 45L, onClick)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium), color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp))
    }
}

@Composable
fun GridFeatureSquareCard(feature: FeatureCardItem, frameStyle: String, modifier: Modifier = Modifier, onClick: () -> Unit, onOpenGearSettings: () -> Unit) {
    val adaptiveTint = remember(feature.customCoverPath, feature.accentColor) {
        val path = feature.customCoverPath
        if (!path.isNullOrBlank() && File(path).exists()) {
            runCatching {
                val bmp = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = 16 })
                if (bmp != null) { val px = bmp.getPixel(bmp.width / 2, bmp.height / 2); bmp.recycle(); Color(px) } else feature.accentColor
            }.getOrDefault(feature.accentColor)
        } else feature.accentColor
    }
    val isCyber = frameStyle != "Polos"
    val cardBg = MaterialTheme.colorScheme.surface

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = if (isCyber) BorderStroke(1.dp, adaptiveTint.copy(alpha = 0.36f)) else null,
        tonalElevation = if (isCyber) 1.dp else 4.dp,
        shadowElevation = if (isCyber) 0.dp else 6.dp,
        modifier = modifier.clip(RoundedCornerShape(20.dp)).cerolynnInteractiveSink(0.94f, 80L, onClick)
    ) {
        Box(modifier = Modifier.background(Brush.verticalGradient(listOf(adaptiveTint.copy(alpha = 0.14f), cardBg, adaptiveTint.copy(alpha = 0.08f))))) {
            Column(modifier = Modifier.padding(10.dp)) {
                Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(adaptiveTint.copy(alpha = 0.24f), MaterialTheme.colorScheme.surfaceVariant)))) {
                    if (!feature.customCoverPath.isNullOrBlank() && File(feature.customCoverPath).exists()) {
                        AsyncImage(model = File(feature.customCoverPath), contentDescription = feature.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        FeatureArtIllustration(feature = feature, modifier = Modifier.fillMaxSize())
                    }
                    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(0.0f to Color.Transparent, 0.58f to Color.Transparent, 1.0f to cardBg.copy(alpha = 0.72f))))
                    if (feature.tagText.isNotBlank() && !feature.tagText.equals("Tidak Ada", ignoreCase = true)) {
                        Surface(shape = CircleShape, color = Color(0xCC0D1015), modifier = Modifier.align(Alignment.TopStart).padding(8.dp)) {
                            Text(feature.tagText, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), color = adaptiveTint, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                    }
                    Surface(shape = CircleShape, color = Color(0xCC0D1015), modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(28.dp).clip(CircleShape).cerolynnInteractiveSink(0.88f, 50L, onOpenGearSettings)) {
                        Box(contentAlignment = Alignment.Center) {
                            Image(painter = painterResource(id = R.drawable.ic_cerolynn_setting), contentDescription = "Atur", contentScale = ContentScale.Crop, modifier = Modifier.size(18.dp).clip(CircleShape))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(feature.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(3.dp))
                Text(feature.subtitle, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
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
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo(); am.getMemoryInfo(mi)
            ramText = String.format(Locale.US, "RAM %.1f/%.1f GB", (mi.totalMem - mi.availMem) / 1073741824.0, mi.totalMem / 1073741824.0)
            val stat = StatFs(Environment.getDataDirectory().path)
            val tot = (stat.blockCountLong * stat.blockSizeLong) / 1073741824.0
            val free = (stat.availableBlocksLong * stat.blockSizeLong) / 1073741824.0
            storageText = String.format(Locale.US, "Storage %.0f/%.0f GB", tot - free, tot)
            delay(1000L)
        }
    }
    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.5.dp, Color(0xFF70A5FF).copy(alpha = 0.55f)), modifier = Modifier.fillMaxWidth().height(146.dp).clip(RoundedCornerShape(22.dp)).cerolynnInteractiveSink(0.96f, 70L, onBannerClick)) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!headerConfig.bannerUri.isNullOrBlank() && File(headerConfig.bannerUri).exists()) {
                AsyncImage(model = File(headerConfig.bannerUri), contentDescription = "Banner", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(Brush.linearGradient(listOf(Color(0xFF0E1626), Color(0xFF1A2942), Color(0xFF0C121D))))
                    drawCircle(Color(0xFF70A5FF).copy(alpha = 0.22f), size.minDimension * 0.65f, Offset(size.width * 0.78f, size.height * 0.35f))
                }
            }
            Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.42f), Color.Transparent, Color.Black.copy(alpha = 0.68f)))))
            Surface(shape = CircleShape, color = Color(0xAA0A0D12), modifier = Modifier.align(Alignment.TopStart).padding(12.dp)) {
                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF4ADE80)))
                    Text("ONLINE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp, fontSize = 10.sp), color = Color.White)
                }
            }
            Row(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Surface(shape = CircleShape, color = Color(0xB30A0D12)) { Text(ramText, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), color = Color(0xFFA8C7FA), modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) }
                Surface(shape = CircleShape, color = Color(0xB30A0D12)) { Text(storageText, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), color = Color(0xFFE2E8F0), modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) }
            }
        }
    }
}

@Composable
private fun FeatureArtIllustration(feature: FeatureCardItem, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height; val c1 = feature.accentColor
        drawCircle(c1.copy(alpha = 0.25f), w * 0.34f, Offset(w * 0.5f, h * 0.5f))
        drawCircle(c1.copy(alpha = 0.48f), w * 0.20f, Offset(w * 0.5f, h * 0.5f))
        drawLine(Color.White.copy(alpha = 0.65f), Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), 1.5.dp.toPx())
    }
}
