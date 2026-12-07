package com.zhenxiang.superimage.home

import android.app.ActivityManager
import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.view.Surface
import android.view.TextureView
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.zhenxiang.superimage.R
import com.zhenxiang.superimage.ui.mono.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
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
                Image(painter = painterResource(id = R.drawable.ic_cerolynn_app_default), contentDescription = "Logo", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(headerConfig.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(headerConfig.subtitle, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onRefreshClick, modifier = Modifier.size(36.dp)) {
            Image(painter = painterResource(id = R.drawable.ic_cerolynn_reload), contentDescription = "Refresh", contentScale = ContentScale.Crop, colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface), modifier = Modifier.size(24.dp).clip(CircleShape))
        }
        IconButton(onClick = onSettingsClick, modifier = Modifier.size(36.dp)) {
            Image(painter = painterResource(id = R.drawable.ic_cerolynn_setting), contentDescription = "Pengaturan", contentScale = ContentScale.Crop, colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface), modifier = Modifier.size(24.dp).clip(CircleShape))
        }
    }
}

@Composable
fun CategoryBubbleChip(label: String, selected: Boolean, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
        modifier = Modifier.clip(CircleShape).cerolynnCategoryChipSink(0.93f, 45L, onLongClick, onClick)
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
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .cerolynnWhiteBeamSheen(autoSweepIntervalMs = 4600L, enabled = feature.sheenEnabled, sheenColor = Color(feature.sheenColorHex))
            .cerolynnInteractiveSink(0.94f, 80L, onClick)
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
                            Image(painter = painterResource(id = R.drawable.ic_cerolynn_setting), contentDescription = "Atur", contentScale = ContentScale.Crop, colorFilter = ColorFilter.tint(Color.White), modifier = Modifier.size(18.dp).clip(CircleShape))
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
fun LiveSystemReactorBanner(headerConfig: HomeHeaderConfig, isVisible: Boolean = true, onBannerClick: () -> Unit) {
    val context = LocalContext.current
    var ramText by remember { mutableStateOf("RAM: -- / -- GB") }
    var storageText by remember { mutableStateOf("Storage: -- / -- GB") }
    LaunchedEffect(isVisible) {
        while (isVisible) {
            val (rStr, sStr) = withContext(Dispatchers.IO) {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                val mi = ActivityManager.MemoryInfo(); am.getMemoryInfo(mi)
                val r = String.format(Locale.US, "RAM %.1f/%.1f GB", (mi.totalMem - mi.availMem) / 1073741824.0, mi.totalMem / 1073741824.0)
                val stat = StatFs(Environment.getDataDirectory().path)
                val tot = (stat.blockCountLong * stat.blockSizeLong) / 1073741824.0
                val free = (stat.availableBlocksLong * stat.blockSizeLong) / 1073741824.0
                r to String.format(Locale.US, "Storage %.0f/%.0f GB", tot - free, tot)
            }
            ramText = rStr
            storageText = sStr
            delay(1800L)
        }
    }

    val bannerFile = remember(headerConfig.bannerUri) {
        headerConfig.bannerUri?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() && it.length() <= 500L * 1024L * 1024L }
    }
    val isVideoBanner = remember(bannerFile) {
        if (bannerFile == null) false else runCatching {
            val hdr = ByteArray(12)
            val n = bannerFile.inputStream().use { it.read(hdr) }
            val isMp4 = n >= 8 && hdr[4] == 0x66.toByte() && hdr[5] == 0x74.toByte() && hdr[6] == 0x79.toByte() && hdr[7] == 0x70.toByte()
            val isMkv = n >= 4 && hdr[0] == 0x1A.toByte() && hdr[1] == 0x45.toByte() && hdr[2] == 0xDF.toByte() && hdr[3] == 0xA3.toByte()
            val ext = bannerFile.extension.lowercase(Locale.US)
            isMp4 || isMkv || ext in setOf("mp4", "webm", "mkv", "3gp", "mov")
        }.getOrDefault(false)
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(22.dp))
            .cerolynnInteractiveSink(0.96f, 70L, onBannerClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (bannerFile != null && isVideoBanner) {
                InstantLoopVideoBanner(videoFile = bannerFile, isVisible = isVisible, modifier = Modifier.fillMaxSize())
            } else if (bannerFile != null) {
                AsyncImage(model = bannerFile, contentDescription = "Banner", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(Brush.linearGradient(listOf(Color(0xFF0E1626), Color(0xFF1A2942), Color(0xFF0C121D))))
                    drawCircle(Color(0xFF70A5FF).copy(alpha = 0.22f), size.minDimension * 0.65f, Offset(size.width * 0.78f, size.height * 0.35f))
                }
            }
            Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.40f), Color.Transparent, Color.Black.copy(alpha = 0.66f)))))
            Surface(shape = CircleShape, color = Color(0xAA0A0D12), modifier = Modifier.align(Alignment.TopStart).padding(12.dp)) {
                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF4ADE80)))
                    Text("READY", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp, fontSize = 10.sp), color = Color.White)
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
private fun InstantLoopVideoBanner(videoFile: File, isVisible: Boolean = true, modifier: Modifier = Modifier) {
    key(videoFile.absolutePath, videoFile.lastModified()) {
        var playerRef by remember { mutableStateOf<MediaPlayer?>(null) }
        LaunchedEffect(playerRef, isVisible) {
            val mp = playerRef ?: return@LaunchedEffect
            runCatching {
                if (isVisible && !mp.isPlaying) mp.start()
                else if (!isVisible && mp.isPlaying) mp.pause()
            }
        }
        DisposableEffect(Unit) {
            onDispose {
                runCatching { playerRef?.stop() }
                runCatching { playerRef?.release() }
                playerRef = null
            }
        }
        AndroidView(
            modifier = modifier,
            factory = { ctx ->
                TextureView(ctx).apply {
                    isOpaque = false
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                            runCatching {
                                val mp = MediaPlayer().apply {
                                    setDataSource(ctx, Uri.fromFile(videoFile))
                                    setSurface(Surface(st))
                                    isLooping = true
                                    setVolume(0f, 0f)
                                    setOnVideoSizeChangedListener { _, vw, vh ->
                                        if (vw > 0 && vh > 0 && width > 0 && height > 0) {
                                            val sx = width.toFloat() / vw
                                            val sy = height.toFloat() / vh
                                            val scale = maxOf(sx, sy)
                                            val m = Matrix()
                                            m.setScale(scale / sx, scale / sy, width / 2f, height / 2f)
                                            setTransform(m)
                                        }
                                    }
                                    setOnPreparedListener { start() }
                                    prepareAsync()
                                }
                                playerRef = mp
                            }
                        }
                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {}
                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                            runCatching { playerRef?.stop() }
                            runCatching { playerRef?.release() }
                            playerRef = null
                            return true
                        }
                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
                    }
                }
            }
        )
    }
}

@Composable
private fun FeatureArtIllustration(feature: FeatureCardItem, modifier: Modifier = Modifier) {
    val defaultRes = when (feature.id) {
        "anime_hd" -> R.drawable.ic_feat_default_anime
        "photo_hd" -> R.drawable.ic_feat_default_photo
        "vector_hd" -> R.drawable.ic_feat_default_vector
        "bg_remover" -> R.drawable.ic_feat_default_bg
        else -> null
    }
    val cachedBmp = remember(feature.id, CerolynnAssetCache.isWarmed) { CerolynnAssetCache.getFeatureBitmap(feature.id) }
    if (cachedBmp != null) {
        Image(bitmap = cachedBmp, contentDescription = feature.title, contentScale = ContentScale.Crop, modifier = modifier)
    } else if (defaultRes != null) {
        Image(painter = painterResource(id = defaultRes), contentDescription = feature.title, contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        Canvas(modifier = modifier) {
            val w = size.width; val h = size.height; val c1 = feature.accentColor
            drawCircle(c1.copy(alpha = 0.25f), w * 0.34f, Offset(w * 0.5f, h * 0.5f))
            drawCircle(c1.copy(alpha = 0.48f), w * 0.20f, Offset(w * 0.5f, h * 0.5f))
            drawLine(Color.White.copy(alpha = 0.65f), Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), 1.5.dp.toPx())
        }
    }
}
