package com.zhenxiang.superimage.home

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun SquareImageCropperDialog(
    sourceUri: Uri,
    outputFileNamePrefix: String = "crop_1x1",
    onDismiss: () -> Unit,
    onConfirmCropped: (String) -> Unit
) {
    val context = LocalContext.current
    val rawBitmap = remember(sourceUri) {
        runCatching { context.contentResolver.openInputStream(sourceUri)?.use { BitmapFactory.decodeStream(it) } }.getOrNull()
    }
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color(0xFF07090D)).pointerInput(rawBitmap) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(1f, 6f)
                    offset += pan
                }
            }
        ) {
            if (rawBitmap != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cropSide = min(size.width, size.height) * 0.84f
                    val cropLeft = (size.width - cropSide) / 2f
                    val cropTop = (size.height - cropSide) / 2f
                    val baseScale = max(cropSide / rawBitmap.width.toFloat(), cropSide / rawBitmap.height.toFloat())
                    val totalScale = baseScale * scale
                    val drawW = rawBitmap.width * totalScale
                    val drawH = rawBitmap.height * totalScale
                    val maxPanX = max(0f, (drawW - cropSide) / 2f)
                    val maxPanY = max(0f, (drawH - cropSide) / 2f)
                    val left = (size.width - drawW) / 2f + offset.x.coerceIn(-maxPanX, maxPanX)
                    val top = (size.height - drawH) / 2f + offset.y.coerceIn(-maxPanY, maxPanY)

                    drawImage(image = rawBitmap.asImageBitmap(), dstOffset = IntOffset(left.roundToInt(), top.roundToInt()), dstSize = IntSize(drawW.roundToInt(), drawH.roundToInt()))
                    drawRect(Color.Black.copy(alpha = 0.62f), Offset.Zero, Size(size.width, cropTop))
                    drawRect(Color.Black.copy(alpha = 0.62f), Offset(0f, cropTop + cropSide), Size(size.width, size.height - cropTop - cropSide))
                    drawRect(Color.Black.copy(alpha = 0.62f), Offset(0f, cropTop), Size(cropLeft, cropSide))
                    drawRect(Color.Black.copy(alpha = 0.62f), Offset(cropLeft + cropSide, cropTop), Size(cropLeft, cropSide))
                    drawRect(color = Color(0xFFA8C7FA), topLeft = Offset(cropLeft, cropTop), size = Size(cropSide, cropSide), style = Stroke(width = 2.dp.toPx()))
                }
            }
            Column(
                modifier = Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)).padding(top = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Sesuaikan Bingkai 1:1", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Cubit layar untuk zoom in/out dan geser posisi", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.72f))
            }
            Row(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)).padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(50.dp)) { Text("Batalkan", color = Color.White) }
                Button(
                    onClick = {
                        if (rawBitmap != null) {
                            val saved = exportCroppedSquare(context, rawBitmap, scale, offset, "${outputFileNamePrefix}_${System.currentTimeMillis()}.png")
                            if (saved != null) onConfirmCropped(saved) else onDismiss()
                        } else onDismiss()
                    },
                    modifier = Modifier.weight(1f).height(50.dp)
                ) { Text("Pakai Foto", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

private fun exportCroppedSquare(context: android.content.Context, src: Bitmap, scale: Float, offset: Offset, fileName: String): String? = runCatching {
    val refBox = 600f
    val baseScale = max(refBox / src.width.toFloat(), refBox / src.height.toFloat())
    val totalScale = baseScale * scale
    val drawW = src.width * totalScale; val drawH = src.height * totalScale
    val maxPanX = max(0f, (drawW - refBox) / 2f); val maxPanY = max(0f, (drawH - refBox) / 2f)
    val leftInDraw = (drawW - refBox) / 2f - offset.x.coerceIn(-maxPanX, maxPanX)
    val topInDraw = (drawH - refBox) / 2f - offset.y.coerceIn(-maxPanY, maxPanY)
    val srcX = (leftInDraw / totalScale).roundToInt().coerceIn(0, src.width - 1)
    val srcY = (topInDraw / totalScale).roundToInt().coerceIn(0, src.height - 1)
    val srcSide = (refBox / totalScale).roundToInt().coerceIn(1, min(src.width - srcX, src.height - srcY))
    val cropped = Bitmap.createBitmap(src, srcX, srcY, srcSide, srcSide)
    val final512 = Bitmap.createScaledBitmap(cropped, 512, 512, true)
    val dir = File(context.filesDir, "cerolynn_covers").apply { mkdirs() }
    val outFile = File(dir, fileName)
    FileOutputStream(outFile).use { final512.compress(Bitmap.CompressFormat.PNG, 95, it) }
    outFile.absolutePath
}.getOrNull()
