package com.zhenxiang.superimage.home

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zhenxiang.realesrgan.UpscalingModel
import com.zhenxiang.superimage.shared.model.InputImage
import com.zhenxiang.superimage.ui.mono.cerolynnInteractiveSink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

internal fun formatReadableBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return if (mb >= 1.0) String.format(Locale.US, "%.2f MB", mb)
    else String.format(Locale.US, "%.0f KB", kb)
}

@Composable
internal fun SmallQueueListView(
    queue: List<InputImage>,
    activeIndex: Int,
    model: UpscalingModel,
    accentColor: Color,
    onSelectIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit,
    onAddMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        itemsIndexed(queue, key = { _, item -> item.tempFile.absolutePath }) { index, item ->
            val isSelected = index == activeIndex
            val fileSizeText = remember(item.tempFile.absolutePath) { formatReadableBytes(item.tempFile.length()) }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isSelected) accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface)
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) accentColor else MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable { onSelectIndex(index) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QueueThumbnailBox(file = item.tempFile, sizeDp = 50)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "${item.width}×${item.height} → ${item.width * model.scale}×${item.height * model.scale}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Ukuran: $fileSizeText",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accentColor
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                // Tombol silang merah tegas & lebih besar
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFEF4444).copy(alpha = 0.20f))
                        .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                        .cerolynnInteractiveSink(sinkScale = 0.88f, delayBeforeActionMs = 50L) {
                            onRemoveIndex(index)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Hapus Foto",
                        tint = Color(0xFFF87171),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        item {
            OutlinedButton(
                onClick = onAddMoreClick,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tambah Gambar Lainnya", color = accentColor, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
internal fun LargePreviewWorkspaceView(
    queue: List<InputImage>,
    activeIndex: Int,
    model: UpscalingModel,
    defaultAccent: Color,
    onSelectIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit,
    onAddMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeItem = queue.getOrNull(activeIndex) ?: return
    val stripListState = rememberLazyListState()

    LaunchedEffect(activeIndex) {
        if (activeIndex in queue.indices) {
            stripListState.animateScrollToItem(activeIndex)
        }
    }

    val previewData by produceState<Pair<ImageBitmap?, Color>>(initialValue = Pair(null, defaultAccent), activeItem.tempFile.absolutePath) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                val bmp = BitmapFactory.decodeFile(activeItem.tempFile.absolutePath, opts)
                if (bmp != null) {
                    val glow = CerolynnPrefsRepository.extractGlowColors(bmp).first
                    Pair(bmp.asImageBitmap(), glow)
                } else Pair(null, defaultAccent)
            }.getOrDefault(Pair(null, defaultAccent))
        }
    }

    val dynamicGlow = previewData.second
    var dragAccum by remember { mutableStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Bingkai pratinjau ukuran TETAP (weight 1f) supaya thumbnail bawah TIDAK ikut naik turun
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(activeIndex, queue.size) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onHorizontalDrag = { _, dragAmount -> dragAccum += dragAmount },
                        onDragEnd = {
                            if (dragAccum < -65f && activeIndex < queue.lastIndex) {
                                onSelectIndex(activeIndex + 1)
                            } else if (dragAccum > 65f && activeIndex > 0) {
                                onSelectIndex(activeIndex - 1)
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            // Pendaran cahaya belakang mengikuti warna foto aktif
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(dynamicGlow.copy(alpha = 0.34f), Color.Transparent),
                        center = center,
                        radius = size.minDimension * 0.56f
                    ),
                    radius = size.minDimension * 0.56f,
                    center = center
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
                    .shadow(16.dp, RoundedCornerShape(22.dp), ambientColor = dynamicGlow.copy(alpha = 0.5f), spotColor = dynamicGlow.copy(alpha = 0.6f))
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF0E121B))
                    .border(1.2.dp, dynamicGlow.copy(alpha = 0.55f), RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center
            ) {
                val bmp = previewData.first
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = activeItem.fileName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(8.dp)
                    )
                } else {
                    CircularProgressIndicator(color = dynamicGlow, modifier = Modifier.size(30.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Info resolusi & ukuran file MB tetap rapi di bawah kotak utama
        val sizeStr = remember(activeItem.tempFile.absolutePath) { formatReadableBytes(activeItem.tempFile.length()) }
        Text(
            text = "Resolusi asli: ${activeItem.width} × ${activeItem.height}  •  $sizeStr",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "Resolusi hasil: ${activeItem.width * model.scale} × ${activeItem.height * model.scale}",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Strip thumbnail bawah yang STAY diam & bisa digeser jari seperti galeri kamera
        LazyRow(
            state = stripListState,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(queue, key = { _, item -> item.tempFile.absolutePath }) { idx, item ->
                val selected = idx == activeIndex
                Box(modifier = Modifier.size(58.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) dynamicGlow else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelectIndex(idx) }
                    ) {
                        QueueThumbnailBox(file = item.tempFile, sizeDp = 58)
                    }
                    // Tombol hapus kecil merah di pojok kanan atas thumbnail
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444))
                            .clickable { onRemoveIndex(idx) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Hapus", tint = Color.White, modifier = Modifier.size(12.dp))
                    }
                }
            }
            item {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                        .cerolynnInteractiveSink(sinkScale = 0.9f, delayBeforeActionMs = 50L, onClick = onAddMoreClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah", tint = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
internal fun QueueThumbnailBox(file: File, sizeDp: Int) {
    val thumb by produceState<ImageBitmap?>(initialValue = null, file.absolutePath) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(
        modifier = Modifier.size(sizeDp.dp).background(Color(0xFF131824)),
        contentAlignment = Alignment.Center
    ) {
        if (thumb != null) {
            Image(bitmap = thumb!!, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}
