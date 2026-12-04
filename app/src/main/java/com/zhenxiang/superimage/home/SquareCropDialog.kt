package com.zhenxiang.superimage.home

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import com.zhenxiang.superimage.ui.mono.MonoAlertDialog
import com.zhenxiang.superimage.ui.mono.MonoCancelDialogButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

@Composable
fun SquareCropDialog(
    imageUri: Uri,
    targetFileName: String,
    onDismiss: () -> Unit,
    onCropped: (savedPath: String, accent: Color, secondary: Color) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var loadedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(imageUri) {
        loadedBitmap = withContext(Dispatchers.IO) {
            decodeSampledBitmap(context, imageUri, 1080)
        }
    }

    MonoAlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text("Sesuaikan Bingkai 1:1") },
        content = { padding, _ ->
            Column(
                modifier = Modifier.padding(padding).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Geser atau cubit gambar untuk mengatur posisi 1:1",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .size(230.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF0C1018))
                        .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp))
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 4f)
                                val maxOffset = (scale - 1f) * 115f
                                offset = Offset(
                                    x = (offset.x + pan.x).coerceIn(-maxOffset, maxOffset),
                                    y = (offset.y + pan.y).coerceIn(-maxOffset, maxOffset)
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = loadedBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = offset.x
                                    translationY = offset.y
                                }
                        )
                    } else {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }

                    // Garis bantu grid 3x3 tipis
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val thirdW = size.width / 3f
                        val thirdH = size.height / 3f
                        val gridColor = Color.White.copy(alpha = 0.22f)
                        drawLine(gridColor, Offset(thirdW, 0f), Offset(thirdW, size.height), 1.dp.toPx())
                        drawLine(gridColor, Offset(thirdW * 2, 0f), Offset(thirdW * 2, size.height), 1.dp.toPx())
                        drawLine(gridColor, Offset(0f, thirdH), Offset(size.width, thirdH), 1.dp.toPx())
                        drawLine(gridColor, Offset(0f, thirdH * 2), Offset(size.width, thirdH * 2), 1.dp.toPx())
                    }
                }
            }
        },
        buttons = {
            MonoCancelDialogButton(onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                enabled = loadedBitmap != null && !isSaving,
                onClick = {
                    val bmp = loadedBitmap ?: return@Button
                    isSaving = true
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            saveCroppedSquare(context, bmp, targetFileName, scale, offset)
                        }
                        isSaving = false
                        onCropped(result.first, result.second.first, result.second.second)
                    }
                }
            ) {
                Text(if (isSaving) "Menyimpan..." else "Pakai Foto", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

private fun decodeSampledBitmap(context: Context, uri: Uri, reqSize: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (bounds.outWidth / sample > reqSize * 2 || bounds.outHeight / sample > reqSize * 2) {
        sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
}

private fun saveCroppedSquare(
    context: Context,
    src: Bitmap,
    fileName: String,
    userScale: Float,
    userOffset: Offset
): Pair<String, Pair<Color, Color>> {
    val outSize = 512
    val outBmp = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(outBmp)
    val baseScale = max(outSize.toFloat() / src.width, outSize.toFloat() / src.height) * userScale
    val ratio = outSize.toFloat() / 230f
    val matrix = Matrix().apply {
        postTranslate(-src.width / 2f, -src.height / 2f)
        postScale(baseScale, baseScale)
        postTranslate(outSize / 2f + userOffset.x * ratio, outSize / 2f + userOffset.y * ratio)
    }
    canvas.drawBitmap(src, matrix, null)

    val dir = File(context.filesDir, "cerolynn_covers").apply { if (!exists()) mkdirs() }
    val outFile = File(dir, "$fileName.png")
    outFile.outputStream().use { outBmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
    val colors = CerolynnPrefsRepository.extractGlowColors(outBmp)
    outBmp.recycle()
    return Pair(outFile.absolutePath, colors)
}
