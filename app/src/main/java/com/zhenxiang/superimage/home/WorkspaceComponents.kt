package com.zhenxiang.superimage.home

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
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
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.zhenxiang.superimage.shared.model.InputImage
import com.zhenxiang.superimage.ui.mono.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

fun isLowRamDevice(context: Context): Boolean {
    val am = context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as android.app.ActivityManager
    val info = android.app.ActivityManager.MemoryInfo()
    am.getMemoryInfo(info)
    return info.totalMem <= 4_500_000_000L
}

data class ImageMetaSummary(val width: Int, val height: Int, val sizeText: String, val dominantGlowColor: Color)

@Composable
fun rememberImageMetaSummary(file: File, fallbackColor: Color): ImageMetaSummary {
    var meta by remember(file.absolutePath, file.length()) {
        val bytes = file.length()
        val sz = when {
            bytes >= 1048576 -> String.format(Locale.US, "%.2f MB", bytes / 1048576f)
            bytes >= 1024 -> "${bytes / 1024} KB"
            else -> "$bytes B"
        }
        mutableStateOf(ImageMetaSummary(1024, 1024, sz, fallbackColor))
    }
    LaunchedEffect(file.absolutePath, file.length()) {
        meta = withContext(Dispatchers.IO) {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            val w = opts.outWidth.coerceAtLeast(1)
            val h = opts.outHeight.coerceAtLeast(1)
            val bytes = file.length()
            val sz = when {
                bytes >= 1048576 -> String.format(Locale.US, "%.2f MB", bytes / 1048576f)
                bytes >= 1024 -> "${bytes / 1024} KB"
                else -> "$bytes B"
            }
            val glow = runCatching {
                val bmp = BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = 16 })
                if (bmp != null) { val px = bmp.getPixel(bmp.width / 2, bmp.height / 2); bmp.recycle(); Color(px).copy(alpha = 0.85f) } else fallbackColor
            }.getOrDefault(fallbackColor)
            ImageMetaSummary(w, h, sz, glow)
        }
    }
    return meta
}

@Composable
fun LargePreviewWorkspaceView(
    queue: List<InputImage>, activeIndex: Int, activeBrain: AiBrainSpec, defaultAccent: Color,
    onSelectIndex: (Int) -> Unit, onRemoveIndex: (Int) -> Unit, onAddMoreClick: () -> Unit
) {
    val activeItem = queue.getOrNull(activeIndex) ?: return
    val meta = rememberImageMetaSummary(activeItem.tempFile, defaultAccent)
    val aspectRatio = (meta.width.toFloat() / meta.height.toFloat()).coerceIn(0.45f, 2.2f)
    var zoomScale by remember(activeItem.tempFile.absolutePath) { mutableStateOf(1f) }
    var panOffset by remember(activeItem.tempFile.absolutePath) { mutableStateOf(Offset.Zero) }

    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .weight(1f).fillMaxWidth().padding(horizontal = 52.dp, vertical = 28.dp)
                .pointerInput(queue.size, activeIndex) {
                    detectTapGestures { tap ->
                        if (queue.size > 1) {
                            onSelectIndex(if (tap.x < size.width / 2f) (if (activeIndex - 1 < 0) queue.lastIndex else activeIndex - 1) else (if (activeIndex + 1 >= queue.size) 0 else activeIndex + 1))
                        }
                    }
                }
                .pointerInput(activeItem.tempFile.absolutePath) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val next = (zoomScale * zoom).coerceIn(1f, 5f)
                        zoomScale = next
                        panOffset = if (next > 1.02f) panOffset + pan else Offset.Zero
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().aspectRatio(aspectRatio, matchHeightConstraintsFirst = true)
                    .graphicsLayer { scaleX = zoomScale; scaleY = zoomScale; translationX = panOffset.x; translationY = panOffset.y; clip = false },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.24f; scaleY = 1.24f; alpha = 0.58f; clip = false }
                        .background(Brush.radialGradient(listOf(meta.dominantGlowColor.copy(alpha = 0.7f), Color.Transparent)), CircleShape).blur(34.dp)
                )
                AsyncImage(
                    model = activeItem.tempFile, contentDescription = null, contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.12f; scaleY = 1.12f; alpha = 0.65f; clip = false }.blur(24.dp)
                )
                AsyncImage(
                    model = activeItem.tempFile, contentDescription = activeItem.fileName, contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp))
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 16.dp)) {
            Text("Resolusi asli: ${meta.width} × ${meta.height} • ${meta.sizeText}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val out = if (activeBrain.engineType == AiEngineType.BG_REMOVER_LOCAL) "Output: ${meta.width} × ${meta.height} • PNG Transparan" else "Resolusi hasil: ${meta.width * activeBrain.scale} × ${meta.height * activeBrain.scale}"
            Text(out, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            itemsIndexed(queue) { index, item ->
                val isSelected = index == activeIndex
                Box(modifier = Modifier.size(54.dp)) {
                    Surface(shape = RoundedCornerShape(12.dp), border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) meta.dominantGlowColor else MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxSize().cerolynnInteractiveSink(0.92f, 40L) { onSelectIndex(index) }) {
                        AsyncImage(model = item.tempFile, contentDescription = item.fileName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    Surface(shape = CircleShape, color = Color(0xCC111318), modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp).size(18.dp).clickable { onRemoveIndex(index) }) {
                        Icon(Icons.Default.Close, contentDescription = "Hapus", tint = Color.White, modifier = Modifier.padding(3.dp))
                    }
                }
            }
            item {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.size(54.dp).cerolynnInteractiveSink(0.92f, 45L, onAddMoreClick)) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Add, contentDescription = "Tambah Foto", tint = MaterialTheme.colorScheme.onSurface) }
                }
            }
        }
    }
}

@Composable
fun SmallQueueListView(
    queue: List<InputImage>, activeIndex: Int, activeBrain: AiBrainSpec, accentColor: Color,
    onSelectIndex: (Int) -> Unit, onRemoveIndex: (Int) -> Unit, onAddMoreClick: () -> Unit
) {
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(queue) { index, item ->
            val meta = rememberImageMetaSummary(item.tempFile, accentColor)
            val isSelected = index == activeIndex
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) accentColor else MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth().cerolynnStaggeredEntrance(index).cerolynnInteractiveSink(0.96f, 50L) { onSelectIndex(index) }) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(model = item.tempFile, contentDescription = item.fileName, contentScale = ContentScale.Crop, modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.fileName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Asli: ${meta.width} × ${meta.height} • ${meta.sizeText}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val out = if (activeBrain.engineType == AiEngineType.BG_REMOVER_LOCAL) "PNG Transparan" else "${meta.width * activeBrain.scale} × ${meta.height * activeBrain.scale}"
                        Text("Hasil: $out", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = accentColor)
                    }
                    IconButton(onClick = { onRemoveIndex(index) }) { Icon(Icons.Default.Close, contentDescription = "Hapus", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
        item {
            OutlinedButton(onClick = onAddMoreClick, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, contentDescription = null); Spacer(modifier = Modifier.width(6.dp)); Text("Tambah Gambar Lain")
            }
        }
    }
}
