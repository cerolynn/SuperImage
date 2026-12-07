package com.zhenxiang.superimage.settings

import android.app.Activity
import android.app.WallpaperManager
import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import com.zhenxiang.superimage.home.*
import com.zhenxiang.superimage.ui.mono.cerolynnInteractiveSink
import com.zhenxiang.superimage.ui.mono.cerolynnStaggeredEntrance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CerolynnIconPickerPane(
    activeIconId: String,
    onApplyIcon: (String) -> Unit,
    onResetDefault: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedId by remember(activeIconId) { mutableStateOf(activeIconId.ifBlank { "default" }) }
    var applyPhase by remember { mutableStateOf(0) }
    var refreshTick by remember { mutableStateOf(0) }
    var appliedLabel by remember { mutableStateOf("") }
    val wallpaperBmp = remember {
        runCatching { WallpaperManager.getInstance(context).drawable?.toBitmap(480, 300)?.asImageBitmap() }.getOrNull()
    }
    val previewRes = CerolynnIconManager.resolveResId(selectedId)
    val iconRows = remember { CerolynnIconManager.options.chunked(4) }
    val activeOpt = remember(activeIconId, refreshTick) {
        CerolynnIconManager.options.find { it.id == activeIconId.ifBlank { "default" } } ?: CerolynnIconManager.options.first()
    }

    LaunchedEffect(Unit) {
        val lbl = CerolynnIconManager.justAppliedLabel
        if (!lbl.isNullOrBlank()) {
            CerolynnIconManager.justAppliedLabel = null
            appliedLabel = lbl
            applyPhase = 3
            delay(750L)
            applyPhase = 0
        }
    }

    fun startApplySequence(targetId: String, isReset: Boolean) {
        if (applyPhase != 0) return
        val label = CerolynnIconManager.options.find { it.id == targetId }?.label ?: "Default"
        appliedLabel = label
        scope.launch {
            applyPhase = 1
            if (isReset) onResetDefault() else onApplyIcon(targetId)
            delay(360L)
            val act = context as? Activity
            val switched = act != null && CerolynnIconManager.switchIconWithoutCrash(act, targetId)
            if (!switched) {
                applyPhase = 2
                refreshTick++
                delay(300L)
                applyPhase = 3
                delay(650L)
                applyPhase = 0
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Box(
                modifier = Modifier.fillMaxWidth().height(152.dp)
                    .cerolynnStaggeredEntrance(index = 0, triggerKey = "icon_$refreshTick")
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
            ) {
                if (wallpaperBmp != null) {
                    Image(bitmap = wallpaperBmp, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF1E3A5F), Color(0xFF3B82F6), Color(0xFF7C3AED)))))
                }
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.24f)))
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                ) {
                    Text(
                        "Aktif: ${activeOpt.label}",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Row(
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(26.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF22C55E).copy(alpha = 0.78f)))
                        Spacer(Modifier.height(4.dp))
                        Text("Galeri", fontSize = 10.sp, color = Color.White.copy(alpha = 0.85f))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            painter = painterResource(id = previewRes),
                            contentDescription = "Pratinjau Icon",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(62.dp).clip(RoundedCornerShape(16.dp)).border(1.5.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("Cerolynn AI", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFEC4899).copy(alpha = 0.78f)))
                        Spacer(Modifier.height(4.dp))
                        Text("Kamera", fontSize = 10.sp, color = Color.White.copy(alpha = 0.85f))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                itemsIndexed(iconRows) { rowIdx, rowOpts ->
                    Row(
                        modifier = Modifier.fillMaxWidth().cerolynnStaggeredEntrance(index = rowIdx + 1, triggerKey = "icon_$refreshTick"),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowOpts.forEach { opt ->
                            val isChosen = opt.id == selectedId
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                                    .background(if (isChosen) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface)
                                    .border(if (isChosen) 2.dp else 1.dp, if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                                    .cerolynnInteractiveSink(0.93f, 25L) { selectedId = opt.id }
                                    .padding(8.dp)
                            ) {
                                Image(painter = painterResource(id = opt.resId), contentDescription = opt.label, contentScale = ContentScale.Crop, modifier = Modifier.size(52.dp).clip(RoundedCornerShape(13.dp)))
                                Spacer(Modifier.height(4.dp))
                                Text(opt.label, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                        repeat(4 - rowOpts.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                    .cerolynnStaggeredEntrance(index = iconRows.size + 1, triggerKey = "icon_$refreshTick"),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { selectedId = "default"; startApplySequence("default", true) },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Hapus", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { startApplySequence(selectedId, false) },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Text("Terapkan", fontWeight = FontWeight.Bold)
                }
            }
        }

        AnimatedVisibility(
            visible = applyPhase > 0,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.65f)).clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.padding(horizontal = 32.dp).fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (applyPhase < 3) {
                            CircularProgressIndicator(modifier = Modifier.size(40.dp), strokeWidth = 3.dp)
                        } else {
                            Surface(shape = CircleShape, color = Color(0xFF22C55E), modifier = Modifier.size(44.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                                }
                            }
                        }
                        Text(
                            when (applyPhase) {
                                1 -> "Menerapkan Icon $appliedLabel..."
                                2 -> "Menyegarkan Tampilan..."
                                else -> "Ikon Berhasil Diganti!"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            when (applyPhase) {
                                1 -> "Menyiapkan ikon baru di latar belakang tanpa lag"
                                2 -> "Memperbarui pratinjau & konfigurasi sistem"
                                else -> "Ikon $appliedLabel sudah aktif & akan tampil di layar utama"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CerolynnAudioCropSheet(
    sourceUri: Uri,
    onDismiss: () -> Unit,
    onSaved: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val durationMs = remember(sourceUri) { CerolynnSoundManager.getAudioDurationMs(context, sourceUri) }
    val clipMs = remember(durationMs) { durationMs.coerceIn(250L, 1000L) }
    val maxStartMs = (durationMs - clipMs).coerceAtLeast(0L)
    var startMs by remember { mutableStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(sourceUri) {
        onDispose { runCatching { player?.stop(); player?.release() } }
    }

    LaunchedEffect(isPlaying, startMs) {
        if (isPlaying) {
            runCatching { player?.stop(); player?.release() }
            val mp = runCatching { MediaPlayer.create(context, sourceUri) }.getOrNull()
            if (mp != null) {
                player = mp
                mp.seekTo(startMs.toInt())
                mp.start()
                delay(clipMs)
                runCatching { if (mp.isPlaying) mp.pause() }
            }
            isPlaying = false
        } else {
            runCatching { if (player?.isPlaying == true) player?.pause() }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.BottomCenter) {
            Surface(
                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                color = Color(0xFF14161D),
                modifier = Modifier.fillMaxWidth().navigationBarsPadding()
            ) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onDismiss) { Icon(Icons.Default.ArrowBack, contentDescription = "Batal", tint = Color.White) }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Potong Touch Sound", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(
                                String.format(java.util.Locale.US, "%.2fs – %.2fs (Maks 1.0s)", startMs / 1000f, (startMs + clipMs) / 1000f),
                                color = Color(0xFF94A3B8), fontSize = 11.sp
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp).clickable(enabled = !isSaving) {
                                isSaving = true
                                scope.launch {
                                    val saved = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        CerolynnSoundManager.trimAudioToWav1Sec(context, sourceUri, startMs, clipMs)
                                    }
                                    isSaving = false
                                    if (saved != null) onSaved(saved) else onDismiss()
                                }
                            }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isSaving) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                                else Icon(Icons.Default.Check, contentDescription = "Simpan", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("1.0s", color = Color(0xFF94A3B8), fontSize = 11.sp, modifier = Modifier.border(1.dp, Color(0xFF334155), CircleShape).padding(horizontal = 8.dp, vertical = 4.dp))
                        Slider(
                            value = if (maxStartMs > 0L) startMs.toFloat() else 0f,
                            valueRange = 0f..maxStartMs.coerceAtLeast(1L).toFloat(),
                            enabled = maxStartMs > 0L,
                            onValueChange = { startMs = it.toLong().coerceIn(0L, maxStartMs) },
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            modifier = Modifier.size(34.dp).clickable { isPlaying = !isPlaying }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isPlaying) Box(modifier = Modifier.size(11.dp).background(Color.Black, RoundedCornerShape(2.dp))) else Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.Black, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    val primaryColor = MaterialTheme.colorScheme.primary
                    Box(
                        modifier = Modifier.fillMaxWidth().height(64.dp)
                            .pointerInput(maxStartMs) {
                                detectHorizontalDragGestures { change, dragAmount ->
                                    change.consume()
                                    if (maxStartMs > 0L && size.width > 0) {
                                        val deltaMs = (-dragAmount / size.width.toFloat() * durationMs.toFloat()).toLong()
                                        startMs = (startMs + deltaMs).coerceIn(0L, maxStartMs)
                                    }
                                }
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val bars = 52
                            val barW = size.width / (bars * 1.75f)
                            val gap = (size.width - bars * barW) / (bars - 1).coerceAtLeast(1)
                            val winFraction = (clipMs.toFloat() / durationMs.toFloat()).coerceIn(0.18f, 0.55f)
                            val winW = size.width * winFraction
                            val winX = if (maxStartMs > 0L) (startMs.toFloat() / maxStartMs.toFloat()) * (size.width - winW) else 0f

                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.14f),
                                topLeft = Offset(winX, 4.dp.toPx()),
                                size = Size(winW, size.height - 8.dp.toPx()),
                                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                            )
                            for (i in 0 until bars) {
                                val x = i * (barW + gap)
                                val amp = 0.25f + 0.72f * kotlin.math.abs(kotlin.math.sin((i + startMs / 140f) * 0.65f))
                                val h = (size.height - 20.dp.toPx()) * amp
                                val y = (size.height - h) / 2f
                                val inBox = x + barW >= winX && x <= winX + winW
                                drawRoundRect(
                                    color = if (inBox) primaryColor else Color(0xFF475569),
                                    topLeft = Offset(x, y),
                                    size = Size(barW, h),
                                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                )
                            }
                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(winX, 4.dp.toPx()),
                                size = Size(winW, size.height - 8.dp.toPx()),
                                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5.dp.toPx())
                            )
                        }
                    }
                }
            }
        }
    }
}
