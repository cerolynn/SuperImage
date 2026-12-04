package com.zhenxiang.superimage.home

import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zhenxiang.superimage.R
import com.zhenxiang.superimage.ui.mono.MonoAlertDialog
import com.zhenxiang.superimage.ui.mono.MonoCancelDialogButton
import com.zhenxiang.superimage.ui.mono.cerolynnInteractiveSink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun CerolynnHubTopBar(
    headerConfig: HomeHeaderConfig,
    onSettingsClick: () -> Unit
) {
    val customLogo by produceState<ImageBitmap?>(initialValue = null, headerConfig.customLogoPath) {
        value = headerConfig.customLogoPath?.let { path ->
            withContext(Dispatchers.IO) {
                runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Logo kiri atas TANPA border, cukup warna latar lembut agar foto/vektor transparan menyatu rapi
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)),
            contentAlignment = Alignment.Center
        ) {
            if (customLogo != null) {
                Image(
                    bitmap = customLogo!!,
                    contentDescription = "Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    painter = painterResource(id = R.drawable.ic_cerolynn_logo),
                    contentDescription = "Logo",
                    tint = Color.Unspecified,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = headerConfig.appTitle,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = headerConfig.appSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .cerolynnInteractiveSink(sinkScale = 0.88f, delayBeforeActionMs = 80L, onClick = onSettingsClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_gear_24),
                contentDescription = stringResource(id = R.string.settings),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
internal fun CategoryBubbleChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val bgColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface
    val borderColor = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.75f) else MaterialTheme.colorScheme.outline
    val textColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, borderColor, CircleShape)
            .cerolynnInteractiveSink(sinkScale = 0.92f, delayBeforeActionMs = 60L, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
            color = textColor
        )
    }
}

@Composable
internal fun GridFeatureSquareCard(
    feature: FeatureCardItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onOpenGearSettings: () -> Unit
) {
    val customBitmap by produceState<ImageBitmap?>(initialValue = null, feature.customImagePath) {
        value = feature.customImagePath?.let { path ->
            withContext(Dispatchers.IO) {
                runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
            }
        }
    }

    val cardShape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .shadow(
                elevation = 8.dp,
                shape = cardShape,
                ambientColor = feature.accentColor.copy(alpha = 0.45f),
                spotColor = feature.accentColor.copy(alpha = 0.55f)
            )
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(feature.accentColor.copy(alpha = 0.65f), MaterialTheme.colorScheme.outline, feature.secondaryGlow.copy(alpha = 0.45f))
                ),
                shape = cardShape
            )
            .cerolynnInteractiveSink(sinkScale = 0.92f, delayBeforeActionMs = 115L, onClick = onClick)
    ) {
        // Pendaran cahaya (blur glow) otomatis menyesuaikan warna foto/aksen fitur
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(listOf(feature.accentColor.copy(alpha = 0.30f), Color.Transparent), Offset(size.width * 0.82f, size.height * 0.18f), size.width * 0.85f),
                radius = size.width * 0.85f,
                center = Offset(size.width * 0.82f, size.height * 0.18f)
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(feature.secondaryGlow.copy(alpha = 0.22f), Color.Transparent), Offset(size.width * 0.18f, size.height * 0.88f), size.width * 0.75f),
                radius = size.width * 0.75f,
                center = Offset(size.width * 0.18f, size.height * 0.88f)
            )
        }

        Column(modifier = Modifier.fillMaxWidth().padding(9.dp)) {
            // Area visual 1:1 / kotak ringkas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.18f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0C1018))
            ) {
                if (customBitmap != null) {
                    Image(
                        bitmap = customBitmap!!,
                        contentDescription = feature.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Overlay halus sesuai gaya Before/After pilihan
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent, feature.accentColor.copy(alpha = 0.22f))
                                )
                            )
                    )
                } else {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val midX = size.width * 0.5f
                        drawRect(Brush.linearGradient(listOf(Color(0xFF141822), feature.accentColor.copy(alpha = 0.16f)), Offset.Zero, Offset(midX, size.height)), size = Size(midX, size.height))
                        drawRect(Brush.linearGradient(listOf(feature.accentColor.copy(alpha = 0.36f), feature.secondaryGlow.copy(alpha = 0.28f), Color(0xFF131B2E)), Offset(midX, 0f), Offset(size.width, size.height)), topLeft = Offset(midX, 0f), size = Size(size.width - midX, size.height))
                        val center = Offset(midX, size.height * 0.52f)
                        drawCircle(feature.accentColor.copy(alpha = 0.25f), size.minDimension * 0.38f, center)
                        drawCircle(feature.secondaryGlow.copy(alpha = 0.38f), size.minDimension * 0.21f, center)
                        if (feature.beforeAfterStyle == BeforeAfterStyle.SPLIT_COMPARE) {
                            drawLine(Color.White.copy(alpha = 0.8f), Offset(midX, 0f), Offset(midX, size.height), 1.5.dp.toPx())
                        }
                    }
                }

                // Badge status di kiri atas
                val topTag = when (feature.beforeAfterStyle) {
                    BeforeAfterStyle.AI_ON_OFF -> "AI ON/OFF"
                    BeforeAfterStyle.SPLIT_COMPARE -> "✦ HD"
                    BeforeAfterStyle.GLOW_FOCUS -> feature.badge
                }
                Box(
                    modifier = Modifier.align(Alignment.TopStart).padding(7.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.62f)).padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(topTag, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = feature.accentColor, fontWeight = FontWeight.SemiBold)
                }

                // Tombol GERIGI di pojok kanan atas masing-masing fitur
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.68f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                        .clickable(onClick = onOpenGearSettings),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_gear_24),
                        contentDescription = "Pengaturan Fitur",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(9.dp))
            Text(
                text = feature.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = feature.subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FeatureGearCustomizeDialog(
    feature: FeatureCardItem,
    allCategories: List<String>,
    onDismiss: () -> Unit,
    onSave: (FeatureCardItem) -> Unit,
    onResetDefault: () -> Unit
) {
    val context = LocalContext.current
    var titleText by remember { mutableStateOf(feature.title) }
    var subtitleText by remember { mutableStateOf(feature.subtitle) }
    var selectedBeforeAfter by remember { mutableStateOf(feature.beforeAfterStyle) }
    var customImagePath by remember { mutableStateOf(feature.customImagePath) }
    var accentColor by remember { mutableStateOf(feature.accentColor) }
    var secondaryGlow by remember { mutableStateOf(feature.secondaryGlow) }
    var selectedCategories by remember { mutableStateOf(feature.defaultCategories.toSet()) }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            if (CerolynnPrefsRepository.checkUriSizeWithinLimit(context, uri)) {
                pendingCropUri = uri
            } else {
                Toast.makeText(context, "Ukuran foto melebihi batas maksimal 100 MB!", Toast.LENGTH_LONG).show()
            }
        }
    }

    MonoAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Atur Kartu Fitur") },
        content = { padding, _ ->
            Column(
                modifier = Modifier
                    .weight(1f, false)
                    .verticalScroll(rememberScrollState())
                    .padding(padding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Nama Fitur Custom
                Text("1. Nama Fitur", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // 2. Metadata / Deskripsi Custom
                Text("2. Metadata / Deskripsi Singkat", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = subtitleText,
                    onValueChange = { subtitleText = it },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                // 3. Tampilan Before / After
                Text("3. Gaya Tampilan Before / After", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                BeforeAfterStyle.values().forEach { styleItem ->
                    val active = styleItem == selectedBeforeAfter
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            .clickable { selectedBeforeAfter = styleItem }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(styleItem.label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        if (active) Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    }
                }

                // 4. Ganti Foto Cover (Max 100MB + Crop 1:1) atau Reset Foto
                Text("4. Foto Sampul Fitur (Maks. 100 MB, Crop 1:1)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { imagePicker.launch("image/*") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Add Custom Image", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = {
                            val base = CerolynnPrefsRepository.hardcodedFeatures.first { it.id == feature.id }
                            customImagePath = null
                            accentColor = base.accentColor
                            secondaryGlow = base.secondaryGlow
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Reset Foto", style = MaterialTheme.typography.labelMedium)
                    }
                }

                // 5. Kategori Fitur (ditaruh di urutan paling bawah sesuai permintaan)
                Text("5. Kategori Fitur", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                allCategories.forEach { cat ->
                    val checked = selectedCategories.contains(cat)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            .clickable {
                                selectedCategories = if (checked) selectedCategories - cat else selectedCategories + cat
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(cat, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        if (checked) Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    }
                }

                // Tombol Reset Semua ke Hardcode Default
                TextButton(
                    onClick = onResetDefault,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reset Semua ke Pengaturan Default Bawaan")
                }
            }
        },
        buttons = {
            MonoCancelDialogButton(onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    onSave(
                        feature.copy(
                            title = titleText.trim().ifEmpty { feature.title },
                            subtitle = subtitleText.trim().ifEmpty { feature.subtitle },
                            beforeAfterStyle = selectedBeforeAfter,
                            customImagePath = customImagePath,
                            accentColor = accentColor,
                            secondaryGlow = secondaryGlow,
                            defaultCategories = selectedCategories.toList()
                        )
                    )
                }
            ) {
                Text("Simpan")
            }
        }
    )

    pendingCropUri?.let { uri ->
        SquareCropDialog(
            imageUri = uri,
            targetFileName = "feature_${feature.id}_${System.currentTimeMillis()}",
            onDismiss = { pendingCropUri = null },
            onCropped = { savedPath, newAccent, newSecondary ->
                customImagePath = savedPath
                accentColor = newAccent
                secondaryGlow = newSecondary
                pendingCropUri = null
            }
        )
    }
}
