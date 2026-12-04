package com.zhenxiang.superimage.home

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zhenxiang.realesrgan.UpscalingModel
import com.zhenxiang.superimage.R
import com.zhenxiang.superimage.shared.model.InputImage
import com.zhenxiang.superimage.shared.model.OutputFormat
import com.zhenxiang.superimage.ui.mono.MonoAlertDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun CompactImageQueueRow(
    index: Int,
    image: InputImage,
    model: UpscalingModel,
    isActive: Boolean,
    onSelect: () -> Unit,
    onRemove: () -> Unit
) {
    val thumb by produceState<ImageBitmap?>(initialValue = null, image.tempFile) {
        value = withContext(Dispatchers.IO) {
            try {
                val opts = BitmapFactory.Options().apply { inSampleSize = 6 }
                BitmapFactory.decodeFile(image.tempFile.absolutePath, opts)?.asImageBitmap()
            } catch (_: Exception) { null }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isActive) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
            .border(1.dp, if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(50.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            if (thumb != null) Image(bitmap = thumb!!, contentDescription = image.fileName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            else Text("#$index", style = MaterialTheme.typography.labelMedium)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(image.fileName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(2.dp))
            Text("${image.width}×${image.height}  →  ${image.width * model.scale}×${image.height * model.scale}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Default.Close, contentDescription = "Hapus", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun MiniThumbnailChip(image: InputImage, selected: Boolean, onClick: () -> Unit, onRemove: () -> Unit) {
    val thumb by produceState<ImageBitmap?>(initialValue = null, image.tempFile) {
        value = withContext(Dispatchers.IO) {
            try {
                val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
                BitmapFactory.decodeFile(image.tempFile.absolutePath, opts)?.asImageBitmap()
            } catch (_: Exception) { null }
        }
    }
    Box(modifier = Modifier.size(48.dp)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(if (selected) 1.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            if (thumb != null) Image(bitmap = thumb!!, contentDescription = image.fileName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Box(
            modifier = Modifier.align(Alignment.TopEnd).size(16.dp).clip(CircleShape).background(MaterialTheme.colorScheme.background.copy(alpha = 0.85f)).clickable(onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Close, contentDescription = "Hapus", modifier = Modifier.size(11.dp), tint = MaterialTheme.colorScheme.onBackground)
        }
    }
}

@Composable
internal fun WorkspaceBottomControls(
    selectedModel: UpscalingModel,
    selectedFormat: OutputFormat,
    imageCount: Int,
    hasActiveImage: Boolean,
    onOpenOptions: () -> Unit,
    onStartUpscale: () -> Unit
) {
    val modelSummary = when (selectedModel) {
        UpscalingModel.X2_PLUS -> "x4 Piksel • Foto"
        UpscalingModel.X4_PLUS -> "x16 Piksel • Foto HD"
        UpscalingModel.X4_PLUS_ANIME -> "x16 Piksel • Anime"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = onOpenOptions,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Icon(painterResource(id = R.drawable.ic_sliders_24), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text("Pilihan", style = MaterialTheme.typography.labelLarge)
                    Text("$modelSummary • ${selectedFormat.formatName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Button(
                onClick = onStartUpscale,
                enabled = hasActiveImage,
                modifier = Modifier.weight(1f).height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(painterResource(id = R.drawable.ic_sparkles_24), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (imageCount > 1) "Tingkatkan ($imageCount)" else "Tingkatkan", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

@Composable
internal fun PilihanOptionsDialog(
    selectedModel: UpscalingModel,
    selectedFormat: OutputFormat,
    onModelSelected: (UpscalingModel) -> Unit,
    onFormatSelected: (OutputFormat) -> Unit,
    onDismiss: () -> Unit
) {
    MonoAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pilihan Peningkatan") },
        content = { padding, _ ->
            Column(
                modifier = Modifier.weight(1f, false).verticalScroll(rememberScrollState()).padding(padding),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Faktor & Mesin AI", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                UpscalingModel.VALUES.forEach { model ->
                    val desc = when (model) {
                        UpscalingModel.X2_PLUS -> "Perbesaran 4x area piksel — cepat & hemat RAM untuk potret"
                        UpscalingModel.X4_PLUS -> "Perbesaran 16x area piksel — detail tajam untuk foto realis"
                        UpscalingModel.X4_PLUS_ANIME -> "Perbesaran 16x area piksel — garis halus untuk anime & ilustrasi"
                    }
                    OptionChoiceCard(stringResource(id = model.labelRes), desc, model == selectedModel) { onModelSelected(model) }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text("Format Keluaran", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                OutputFormat.VALUES.forEach { fmt ->
                    val desc = if (fmt == OutputFormat.PNG) "Ideal untuk ilustrasi, logo, dan teks tanpa kompresi pecah."
                    else "Ideal untuk foto asli dengan ukuran file yang lebih ringan."
                    OptionChoiceCard(fmt.formatName, desc, fmt == selectedFormat) { onFormatSelected(fmt) }
                }
            }
        },
        buttons = { Button(onClick = onDismiss) { Text("Selesai") } }
    )
}

@Composable
private fun OptionChoiceCard(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    val bgColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(bgColor).clickable(onClick = onClick).padding(12.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = contentColor)
        Spacer(modifier = Modifier.height(2.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = contentColor.copy(alpha = if (selected) 0.9f else 0.75f))
    }
}
