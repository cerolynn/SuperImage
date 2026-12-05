package com.zhenxiang.superimage.home

import android.app.ActivityManager
import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.zhenxiang.realesrgan.UpscalingModel
import com.zhenxiang.superimage.shared.model.InputImage
import com.zhenxiang.superimage.ui.mono.cerolynnInteractiveSink
import com.zhenxiang.superimage.ui.mono.cerolynnStaggeredEntrance
import java.io.File
import java.util.Locale

data class ImageMetaSummary(
    val width: Int,
    val height: Int,
    val sizeText: String,
    val dominantGlowColor: Color
)

@Composable
fun rememberImageMetaSummary(file: File, fallbackColor: Color): ImageMetaSummary {
    return remember(file.absolutePath, file.length()) {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        val w = opts.outWidth.coerceAtLeast(1)
        val h = opts.outHeight.coerceAtLeast(1)
        val bytes = file.length()
        val sizeStr = when {
            bytes >= 1024 * 1024 -> String.format(Locale.US, "%.2f MB", bytes / (1024f * 1024f))
            bytes >= 1024 -> "${bytes / 1024} KB"
            else -> "$bytes B"
        }
        val glow = runCatching {
            val sampleOpts = BitmapFactory.Options().apply { inSampleSize = 16 }
            val bmp = BitmapFactory.decodeFile(file.absolutePath, sampleOpts)
            if (bmp != null) {
                val pixel = bmp.getPixel(bmp.width / 2, bmp.height / 2)
                bmp.recycle()
                Color(pixel).copy(alpha = 0.85f)
            } else fallbackColor
        }.getOrDefault(fallbackColor)
        ImageMetaSummary(w, h, sizeStr, glow)
    }
}

fun isLowRamDevice(context: Context): Boolean {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val info = ActivityManager.MemoryInfo()
    am.getMemoryInfo(info)
    return info.totalMem <= 4_500_000_000L
}

@Composable
fun LargePreviewWorkspaceView(
    queue: List<InputImage>,
    activeIndex: Int,
    activeBrain: AiBrainSpec,
    defaultAccent: Color,
    onSelectIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit,
    onAddMoreClick: () -> Unit
) {
    val activeItem = queue.getOrNull(activeIndex) ?: return
    val meta = rememberImageMetaSummary(activeItem.tempFile, defaultAccent)
    val aspectRatio = (meta.width.toFloat() / meta.height.toFloat()).coerceIn(0.45f, 2.2f)

    var zoomScale by remember(activeItem.tempFile.absolutePath) { mutableStateOf(1f) }
    var panOffset by remember(activeItem.tempFile.absolutePath) { mutableStateOf(Offset.Zero) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Area Foto Utama Tanpa Border + Glow Dinamis + Pinch Zoom + Tap Kiri/Kanan
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 46.dp, vertical = 24.dp)
                .pointerInput(queue.size, activeIndex) {
                    detectTapGestures { tapOffset ->
                        if (queue.size > 1) {
                            if (tapOffset.x < size.width / 2f) {
                                val prev = if (activeIndex - 1 < 0) queue.lastIndex else activeIndex - 1
                                onSelectIndex(prev)
                            } else {
                                val next = if (activeIndex + 1 >= queue.size) 0 else activeIndex + 1
                                onSelectIndex(next)
                            }
                        }
                    }
                }
                .pointerInput(activeItem.tempFile.absolutePath) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (zoomScale * zoom).coerceIn(1f, 5f)
                        zoomScale = nextScale
                        panOffset = if (nextScale > 1.02f) panOffset + pan else Offset.Zero
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspectRatio, matchHeightConstraintsFirst = true)
                    .graphicsLayer {
                        scaleX = zoomScale
                        scaleY = zoomScale
                        translationX = panOffset.x
                        translationY = panOffset.y
                    },
                contentAlignment = Alignment.Center
            ) {
                // Pendaran glow langsung dari balik foto tanpa kotak border
                AsyncImage(
                    model = activeItem.tempFile,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.15f
                            scaleY = 1.15f
                            alpha = 0.78f
                        }
                        .blur(26.dp)
                )

                AsyncImage(
                    model = activeItem.tempFile,
                    contentDescription = activeItem.fileName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(16.dp))
                )
            }
        }

        // Info Resolusi Asli -> Hasil
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Text(
                text = "Resolusi asli: ${meta.width} × ${meta.height} • ${meta.sizeText}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val resultText = if (activeBrain.engineType == AiEngineType.BG_REMOVER_LOCAL) {
                "Output: ${meta.width} × ${meta.height} • PNG Transparan"
            } else {
                "Resolusi hasil: ${meta.width * activeBrain.scale} × ${meta.height * activeBrain.scale}"
            }
            Text(
                text = resultText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Strip Thumbnail Bawah (Tetap stabil & bisa geser banyak foto)
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(queue) { index, item ->
                val isSelected = index == activeIndex
                Box(modifier = Modifier.size(54.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) meta.dominantGlowColor else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxSize()
                            .cerolynnInteractiveSink(sinkScale = 0.92f, delayBeforeActionMs = 40L) {
                                onSelectIndex(index)
                            }
                    ) {
                        AsyncImage(
                            model = item.tempFile,
                            contentDescription = item.fileName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color(0xCC111318),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 4.dp, y = (-4).dp)
                            .size(18.dp)
                            .clickable { onRemoveIndex(index) }
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Hapus", tint = Color.White, modifier = Modifier.padding(3.dp))
                    }
                }
            }
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .size(54.dp)
                        .cerolynnInteractiveSink(sinkScale = 0.92f, delayBeforeActionMs = 45L, onClick = onAddMoreClick)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Add, contentDescription = "Tambah Foto", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}

@Composable
fun SmallQueueListView(
    queue: List<InputImage>,
    activeIndex: Int,
    activeBrain: AiBrainSpec,
    accentColor: Color,
    onSelectIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit,
    onAddMoreClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        itemsIndexed(queue) { index, item ->
            val meta = rememberImageMetaSummary(item.tempFile, accentColor)
            val isSelected = index == activeIndex
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .cerolynnStaggeredEntrance(index = index)
                    .cerolynnInteractiveSink(sinkScale = 0.96f, delayBeforeActionMs = 50L) { onSelectIndex(index) }
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = item.tempFile,
                        contentDescription = item.fileName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.fileName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Asli: ${meta.width} × ${meta.height} • ${meta.sizeText}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val outText = if (activeBrain.engineType == AiEngineType.BG_REMOVER_LOCAL) "PNG Transparan" else "${meta.width * activeBrain.scale} × ${meta.height * activeBrain.scale}"
                        Text("Hasil: $outText", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = accentColor)
                    }
                    IconButton(onClick = { onRemoveIndex(index) }) {
                        Icon(Icons.Default.Close, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item {
            OutlinedButton(onClick = onAddMoreClick, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tambah Gambar Lain")
            }
        }
    }
}
