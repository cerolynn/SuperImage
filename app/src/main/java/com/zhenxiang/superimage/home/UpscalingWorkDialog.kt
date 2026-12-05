package com.zhenxiang.superimage.home

import androidx.compose.foundation.Image

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.zhenxiang.realesrgan.InterpreterError
import com.zhenxiang.realesrgan.JNIProgressTracker
import com.zhenxiang.superimage.R
import com.zhenxiang.superimage.ui.mono.*
import com.zhenxiang.superimage.ui.theme.spacing
import com.zhenxiang.superimage.ui.utils.RowSpacer
import com.zhenxiang.superimage.utils.IntentUtils
import com.zhenxiang.superimage.utils.TimeUtils
import com.zhenxiang.superimage.work.RealESRGANWorker
import com.zhenxiang.superimage.work.RealESRGANWorkerManager
import java.io.File
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun UpscalingWork(
    inputData: RealESRGANWorker.InputData,
    progress: RealESRGANWorker.Progress,
    onDismissRequest: () -> Unit,
    onMinimizeToBackground: () -> Unit,
    onCancelClicked: () -> Unit,
    onRetryClicked: () -> Unit,
    onOpenOutputImageClicked: (Intent) -> Unit,
) = when (progress) {
    is RealESRGANWorker.Progress.Running -> RunningDialog(progress, onMinimizeToBackground, onCancelClicked)
    is RealESRGANWorker.Progress.Success -> SuccessDialog(inputData, progress, onDismissRequest, onOpenOutputImageClicked)
    is RealESRGANWorker.Progress.Failed -> FailedDialog(progress, onDismissRequest, onRetryClicked)
}

@Composable
private fun RunningDialog(
    progress: RealESRGANWorker.Progress.Running,
    onMinimizeToBackground: () -> Unit,
    onCancelClicked: () -> Unit
) {
    val statusVerb by CerolynnProgressLock.activeStatusVerb.collectAsState()
    MonoAlertDialog(
        onDismissRequest = onMinimizeToBackground,
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        title = {
            Text(
                if (progress.progress == JNIProgressTracker.INDETERMINATE_PROGRESS) "Menyiapkan Otak AI..."
                else "$statusVerb Gambar (${progress.progress.roundToInt()}%)"
            )
        },
        content = { padding, _ ->
            Column(modifier = Modifier.padding(padding)) {
                if (progress.progress == JNIProgressTracker.INDETERMINATE_PROGRESS) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(vertical = MaterialTheme.spacing.level3))
                } else {
                    LinearProgressIndicator(
                        progress = progress.progress / 100,
                        modifier = Modifier.fillMaxWidth().padding(vertical = MaterialTheme.spacing.level3)
                    )
                }
                Text(
                    if (progress.estimatedMillisLeft == JNIProgressTracker.INDETERMINATE_TIME) "Sedang memproses secara lokal di perangkat..."
                    else stringResource(id = R.string.progress_and_estimated_time_template, progress.progress.roundToInt(), TimeUtils.periodToString(LocalContext.current, progress.estimatedMillisLeft))
                )
            }
        },
        buttons = {
            TextButton(onClick = onMinimizeToBackground) { Text("Jalan di latar belakang") }
            RowSpacer()
            MonoCancelDialogButton(onClick = onCancelClicked)
        }
    )
}

@Composable
private fun SuccessDialog(
    inputData: RealESRGANWorker.InputData,
    progress: RealESRGANWorker.Progress.Success,
    onDismissRequest: () -> Unit,
    onOpenOutputImageClicked: (Intent) -> Unit,
) {
    val context = LocalContext.current
    val info = remember(progress.outputFileUri) { queryOutputImageInfo(context, progress.outputFileUri) }
    val beforeFile = remember(inputData.tempFileName) { RealESRGANWorkerManager.getTempFile(context, inputData.tempFileName) }
    var viewMode by remember { mutableStateOf(0) } // 0 = Hasil Akhir, 1 = Sebelumnya, 2 = Bandingkan

    MonoAlertDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = false, usePlatformDefaultWidth = false),
        title = {
            Text(
                text = "✓ Selesai (${TimeUtils.periodToString(context, progress.executionTime)})",
                color = Color(0xFF4ADE80),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        content = { padding, _ ->
            Column(modifier = Modifier.padding(padding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Nama: ${info?.displayName ?: inputData.originalFileName}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        Text("Ukuran: ${info?.dimensions ?: "-"} • Total: ${info?.sizeFormatted ?: "-"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Disimpan ke folder: Pictures/${CerolynnPrefsRepository.getOutputFolderName(context)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Hasil Akhir", "Sebelumnya", "Bandingkan").forEachIndexed { index, title ->
                        val active = viewMode == index
                        Surface(
                            shape = CircleShape,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.weight(1f).clickable { viewMode = index }
                        ) {
                            Box(modifier = Modifier.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                ResultInteractivePreviewBox(
                    beforeFile = beforeFile,
                    afterUri = progress.outputFileUri,
                    viewMode = viewMode
                )
            }
        },
        buttons = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "image/*"
                            putExtra(Intent.EXTRA_STREAM, progress.outputFileUri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Bagikan Hasil"))
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(46.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = "Bagikan", modifier = Modifier.size(20.dp))
                }
                Button(
                    onClick = { onOpenOutputImageClicked(IntentUtils.viewImageIntent(progress.outputFileUri)) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(14.dp)).cerolynnWhiteBeamSheen()
                ) {
                    Text("Buka", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onDismissRequest,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(46.dp)
                ) {
                    Text("Tutup")
                }
            }
        }
    )
}

@Composable
private fun ResultInteractivePreviewBox(
    beforeFile: File?,
    afterUri: Uri,
    viewMode: Int
) {
    var zoomScale by remember(viewMode) { mutableStateOf(1f) }
    var panOffset by remember(viewMode) { mutableStateOf(Offset.Zero) }
    var splitFraction by remember { mutableStateOf(0.5f) }
    var draggingHandle by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0A0D12))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .pointerInput(viewMode) {
                // Pinch zoom & pan di seluruh area pratinjau (hanya aktif saat tidak menyeret lingkaran slider)
                detectTransformGestures { _, pan, zoom, _ ->
                    if (!draggingHandle) {
                        val next = (zoomScale * zoom).coerceIn(1f, 6f)
                        zoomScale = next
                        panOffset = if (next > 1.02f) panOffset + pan else Offset.Zero
                    }
                }
            }
            .pointerInput(viewMode) {
                if (viewMode == 2) {
                    // Garis pemisah HANYA bergeser kalau jari menyentuh area lingkaran tengah
                    detectDragGestures(
                        onDragStart = { startPos ->
                            val handleCenter = Offset(size.width * splitFraction, size.height * 0.5f)
                            draggingHandle = hypot(startPos.x - handleCenter.x, startPos.y - handleCenter.y) <= 44.dp.toPx()
                        },
                        onDragEnd = { draggingHandle = false },
                        onDragCancel = { draggingHandle = false },
                        onDrag = { change, _ ->
                            if (draggingHandle) {
                                change.consume()
                                splitFraction = (change.position.x / size.width.toFloat()).coerceIn(0.06f, 0.94f)
                            }
                        }
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val transformMod = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = zoomScale
                scaleY = zoomScale
                translationX = panOffset.x
                translationY = panOffset.y
            }

        when (viewMode) {
            0 -> AsyncImage(model = afterUri, contentDescription = "Hasil Akhir", contentScale = ContentScale.Fit, modifier = transformMod)
            1 -> AsyncImage(model = beforeFile ?: afterUri, contentDescription = "Sebelumnya", contentScale = ContentScale.Fit, modifier = transformMod)
            else -> {
                AsyncImage(model = afterUri, contentDescription = "Sesudah", contentScale = ContentScale.Fit, modifier = transformMod)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { clip = true }
                        .drawWithSplitClip(splitFraction)
                ) {
                    AsyncImage(model = beforeFile ?: afterUri, contentDescription = "Sebelum", contentScale = ContentScale.Fit, modifier = transformMod)
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val splitX = size.width * splitFraction
                    val midY = size.height * 0.5f
                    drawLine(Color.White, start = Offset(splitX, 0f), end = Offset(splitX, size.height), strokeWidth = 2.dp.toPx())
                    drawCircle(Color(0xFF0D1015), radius = 16.dp.toPx(), center = Offset(splitX, midY))
                    drawCircle(Color.White, radius = 16.dp.toPx(), center = Offset(splitX, midY), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
                }

                Row(
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(shape = CircleShape, color = Color(0xAA000000)) {
                        Text("Sebelum", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                    Surface(shape = CircleShape, color = Color(0xAA000000)) {
                        Text("Sesudah", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Color(0xFFA8C7FA), modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
            }
        }
    }
}

private fun Modifier.drawWithSplitClip(splitFraction: Float): Modifier = this.drawWithContent {
    val path = Path().apply {
        addRect(Rect(0f, 0f, size.width * splitFraction, size.height))
    }
    clipPath(path) {
        this@drawWithContent.drawContent()
    }
}

@Composable
private fun FailedDialog(progress: RealESRGANWorker.Progress.Failed, onDismissRequest: () -> Unit, onRetryClicked: () -> Unit) = MonoAlertDialog(
    onDismissRequest = onDismissRequest,
    title = { Text(if (progress.error == InterpreterError.CREATE_SESSION) stringResource(id = R.string.upscaling_worker_error_no_backend_title) else "Gagal Memproses Gambar") },
    content = { padding, _ ->
        Text(
            modifier = Modifier.padding(padding),
            text = stringResource(id = if (progress.error == InterpreterError.CREATE_SESSION) R.string.upscaling_worker_error_no_backend_desc else R.string.upscaling_worker_error_notification_title, "")
        )
    },
    buttons = {
        MonoCancelDialogButton(onClick = onDismissRequest)
        RowSpacer()
        TextButton(onClick = onRetryClicked) { Text(stringResource(id = R.string.retry)) }
    }
)

private data class OutputImageInfo(val displayName: String, val dimensions: String, val sizeFormatted: String)

private fun queryOutputImageInfo(context: Context, uri: Uri): OutputImageInfo? = runCatching {
    var name = "cerolynn_output.png"
    var sizeBytes = 0L
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
        if (c.moveToFirst()) {
            val nIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sIdx = c.getColumnIndex(OpenableColumns.SIZE)
            if (nIdx >= 0) name = c.getString(nIdx) ?: name
            if (sIdx >= 0) sizeBytes = c.getLong(sIdx)
        }
    }
    if (sizeBytes <= 0L) {
        sizeBytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes().size.toLong() } ?: 0L }.getOrDefault(0L)
    }
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    val dims = if (opts.outWidth > 0 && opts.outHeight > 0) "${opts.outWidth} × ${opts.outHeight} px" else "-"
    val sizeStr = when {
        sizeBytes >= 1024 * 1024 -> String.format(Locale.US, "%.2f MB", sizeBytes / (1024f * 1024f))
        sizeBytes >= 1024 -> "${sizeBytes / 1024} KB"
        else -> "$sizeBytes B"
    }
    OutputImageInfo(name, dims, sizeStr)
}.getOrNull()
