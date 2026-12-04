package com.zhenxiang.superimage.home

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private enum class ResultViewTab(val label: String) {
    AFTER("Hasil Akhir"),
    BEFORE("Sebelumnya"),
    COMPARE("Bandingkan")
}

private data class OutputMediaSummary(
    val displayName: String,
    val resolutionText: String,
    val sizeText: String,
    val folderPath: String,
    val beforeBitmap: ImageBitmap?,
    val afterBitmap: ImageBitmap?
)

@Composable
internal fun UpscalingWork(
    inputData: RealESRGANWorker.InputData,
    progress: RealESRGANWorker.Progress,
    onDismissRequest: () -> Unit,
    onCancelClicked: () -> Unit,
    onRetryClicked: () -> Unit,
    onOpenOutputImageClicked: (Intent) -> Unit,
    onMinimizeToBackground: () -> Unit = {}
) = MonoAlertDialog(
    onDismissRequest = {
        if (progress is RealESRGANWorker.Progress.Running) onMinimizeToBackground()
        else onDismissRequest()
    },
    properties = DialogProperties(dismissOnClickOutside = false, usePlatformDefaultWidth = false),
    title = if (progress is RealESRGANWorker.Progress.Failed && progress.error == InterpreterError.CREATE_SESSION) {
        { Text(stringResource(id = R.string.upscaling_worker_error_no_backend_title)) }
    } else null,
    content = { padding, _ ->
        when (progress) {
            is RealESRGANWorker.Progress.Failed -> Text(
                modifier = Modifier.padding(padding),
                text = if (progress.error == InterpreterError.CREATE_SESSION) {
                    stringResource(id = R.string.upscaling_worker_error_no_backend_desc)
                } else {
                    stringResource(id = R.string.upscaling_worker_error_notification_title, inputData.originalFileName)
                }
            )
            is RealESRGANWorker.Progress.Running -> {
                val isIndeterminate = progress.progress == JNIProgressTracker.INDETERMINATE_PROGRESS
                val fraction = if (isIndeterminate) 0f else (progress.progress.coerceIn(0f, 100f) / 100f)

                Column(
                    modifier = Modifier.padding(padding).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(id = R.string.upscaling_worker_notification_title, inputData.originalFileName),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Bar progres mengisi seiring waktu seperti bar notifikasi
                    if (isIndeterminate) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    } else {
                        LinearProgressIndicator(
                            progress = fraction,
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }

                    Text(
                        modifier = Modifier.padding(vertical = MaterialTheme.spacing.level3),
                        text = when {
                            isIndeterminate -> stringResource(id = R.string.progress_indeterminate)
                            progress.estimatedMillisLeft == JNIProgressTracker.INDETERMINATE_TIME -> stringResource(
                                id = R.string.progress_template,
                                progress.progress.coerceAtMost(100f).roundToInt()
                            )
                            else -> stringResource(
                                id = R.string.progress_and_estimated_time_template,
                                progress.progress.coerceAtMost(100f).roundToInt(),
                                TimeUtils.periodToString(LocalContext.current, progress.estimatedMillisLeft)
                            )
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(id = R.string.upscaling_worker_notification_desc),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            is RealESRGANWorker.Progress.Success -> {
                SuccessResultContent(
                    inputData = inputData,
                    progress = progress,
                    modifier = Modifier.weight(1f, false).padding(padding)
                )
            }
        }
    },
    buttons = {
        when (progress) {
            is RealESRGANWorker.Progress.Failed -> {
                if (progress.error != InterpreterError.CREATE_SESSION) {
                    MonoCancelDialogButton(onDismissRequest)
                    RowSpacer()
                    MonoButton(onClick = onRetryClicked) {
                        MonoButtonIcon(painterResource(id = R.drawable.ic_arrow_clockwise_24), contentDescription = null)
                        EllipsisText(stringResource(id = R.string.retry))
                    }
                } else {
                    MonoCloseDialogButton(onDismissRequest)
                }
            }
            is RealESRGANWorker.Progress.Running -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Tombol Batalkan warna merah tegas
                    Button(
                        onClick = onCancelClicked,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFDC2626),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text("Batalkan", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    // Tombol pojok kanan: Jalan di latar belakang
                    TextButton(
                        onClick = onMinimizeToBackground,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Jalan di latar belakang",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            is RealESRGANWorker.Progress.Success -> {
                val context = LocalContext.current
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismissRequest,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text("Tutup", fontSize = 12.sp)
                    }
                    // Buka
                    Button(
                        onClick = {
                            onOpenOutputImageClicked(IntentUtils.viewImageIntent(progress.outputFileUri))
                            onDismissRequest()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(painterResource(id = R.drawable.outline_launch_24), contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Buka", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    // Bagikan
                    FilledTonalButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/*"
                                putExtra(Intent.EXTRA_STREAM, progress.outputFileUri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Bagikan hasil gambar"))
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Bagikan", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
)

@Composable
private fun SuccessResultContent(
    inputData: RealESRGANWorker.InputData,
    progress: RealESRGANWorker.Progress.Success,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(ResultViewTab.COMPARE) }
    var splitRatio by remember { mutableStateOf(0.5f) }
    var zoomScale by remember { mutableStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val summary by produceState<OutputMediaSummary?>(initialValue = null, progress.outputFileUri) {
        value = withContext(Dispatchers.IO) {
            loadOutputSummary(context, inputData, progress.outputFileUri)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "✓ Peningkatan Selesai (${TimeUtils.periodToString(context, progress.executionTime)})",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = Color(0xFF34D399)
        )

        // Kartu detail info hasil & folder tujuan
        val info = summary
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = "Nama: ${info?.displayName ?: inputData.originalFileName}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Ukuran: ${info?.resolutionText ?: "Memuat..."}  •  Total: ${info?.sizeText ?: "..."}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Disimpan ke folder: ${info?.folderPath ?: "Pictures/${CerolynnPrefsRepository.getOutputFolderName(context)}"}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Tab pilihan: Hasil Akhir | Sebelumnya | Bandingkan
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ResultViewTab.values().forEach { tab ->
                val selected = tab == activeTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                        .clickable {
                            activeTab = tab
                            if (tab != ResultViewTab.COMPARE) {
                                zoomScale = 1f
                                panOffset = Offset.Zero
                            }
                        }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Kanvas Pratinjau / Bandingkan Sebelum-Sesudah + Pinch Zoom
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0B0E14))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                .pointerInput(activeTab) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        zoomScale = (zoomScale * zoom).coerceIn(1f, 5f)
                        if (zoomScale > 1.02f) {
                            val maxPan = (zoomScale - 1f) * 140f
                            panOffset = Offset(
                                (panOffset.x + pan.x).coerceIn(-maxPan, maxPan),
                                (panOffset.y + pan.y).coerceIn(-maxPan, maxPan)
                            )
                        } else {
                            panOffset = Offset.Zero
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            val beforeBmp = info?.beforeBitmap
            val afterBmp = info?.afterBitmap

            if (afterBmp == null) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp))
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoomScale
                            scaleY = zoomScale
                            translationX = panOffset.x
                            translationY = panOffset.y
                        }
                ) {
                    when (activeTab) {
                        ResultViewTab.AFTER -> {
                            Image(bitmap = afterBmp, contentDescription = "Hasil Akhir", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                        }
                        ResultViewTab.BEFORE -> {
                            Image(bitmap = beforeBmp ?: afterBmp, contentDescription = "Sebelumnya", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                        }
                        ResultViewTab.COMPARE -> {
                            // Lapisan bawah: Hasil Akhir (Sesudah)
                            Image(bitmap = afterBmp, contentDescription = "Sesudah", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                            // Lapisan atas terpotong: Sebelumnya
                            if (beforeBmp != null) {
                                Image(
                                    bitmap = beforeBmp,
                                    contentDescription = "Sebelum",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .drawWithContent {
                                            clipRect(right = size.width * splitRatio) {
                                                this@drawWithContent.drawContent()
                                            }
                                        }
                                )
                            }
                            // Garis pemisah vertikal & kenop geser tengah
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val x = size.width * splitRatio
                                drawLine(Color.White, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx())
                                drawCircle(Color(0xFF0F172A), 14.dp.toPx(), Offset(x, size.height / 2f))
                                drawCircle(Color.White, 14.dp.toPx(), Offset(x, size.height / 2f), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
                            }
                        }
                    }
                }

                if (activeTab == ResultViewTab.COMPARE) {
                    // Overlay gestur geser split bar yang responsif
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures { _, dragAmount ->
                                    if (size.width > 0) {
                                        splitRatio = (splitRatio + dragAmount / size.width.toFloat()).coerceIn(0.05f, 0.95f)
                                    }
                                }
                            }
                    )
                    Row(
                        modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Sebelum", fontSize = 10.sp, color = Color.White, modifier = Modifier.clip(CircleShape).background(Color.Black.copy(0.6f)).padding(horizontal = 8.dp, vertical = 2.dp))
                        Text("Cubit untuk Zoom • Geser Garis", fontSize = 10.sp, color = Color(0xFFA8C7FA), modifier = Modifier.clip(CircleShape).background(Color.Black.copy(0.6f)).padding(horizontal = 8.dp, vertical = 2.dp))
                        Text("Sesudah", fontSize = 10.sp, color = Color.White, modifier = Modifier.clip(CircleShape).background(Color.Black.copy(0.6f)).padding(horizontal = 8.dp, vertical = 2.dp))
                    }
                }
            }
        }
    }
}

private fun loadOutputSummary(
    context: Context,
    inputData: RealESRGANWorker.InputData,
    outputUri: Uri
): OutputMediaSummary {
    var displayName = inputData.originalFileName
    var byteSize = 0L
    runCatching {
        context.contentResolver.query(outputUri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0 && !c.isNull(nameIdx)) displayName = c.getString(nameIdx)
                if (sizeIdx >= 0 && !c.isNull(sizeIdx)) byteSize = c.getLong(sizeIdx)
            }
        }
    }

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching { context.contentResolver.openInputStream(outputUri)?.use { BitmapFactory.decodeStream(it, null, bounds) } }
    val resText = if (bounds.outWidth > 0) "${bounds.outWidth} × ${bounds.outHeight} px" else "-"

    var sample = 1
    while (bounds.outWidth / sample > 1280 || bounds.outHeight / sample > 1280) sample *= 2
    val afterBmp = runCatching {
        context.contentResolver.openInputStream(outputUri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
        }
    }.getOrNull()

    val tempFile = RealESRGANWorkerManager.getTempFile(context, inputData.tempFileName)
    val beforeBmp = runCatching {
        if (tempFile.exists()) {
            BitmapFactory.decodeFile(tempFile.absolutePath, BitmapFactory.Options().apply { inSampleSize = 2 })?.asImageBitmap()
        } else null
    }.getOrNull()

    val folderName = CerolynnPrefsRepository.getOutputFolderName(context)
    return OutputMediaSummary(
        displayName = displayName,
        resolutionText = resText,
        sizeText = formatReadableBytes(byteSize),
        folderPath = "Pictures/$folderName",
        beforeBitmap = beforeBmp,
        afterBitmap = afterBmp
    )
}
