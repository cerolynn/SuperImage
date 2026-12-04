package com.zhenxiang.superimage.home

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arkivanov.essenty.lifecycle.ext.collectAsStateWithLifecycle
import com.zhenxiang.realesrgan.UpscalingModel
import com.zhenxiang.superimage.R
import com.zhenxiang.superimage.shared.model.DataState
import com.zhenxiang.superimage.shared.model.OutputFormat
import com.zhenxiang.superimage.ui.mono.CerolynnTransitionController
import com.zhenxiang.superimage.ui.mono.MonoAlertDialog
import com.zhenxiang.superimage.ui.mono.MonoCloseDialogButton
import com.zhenxiang.superimage.ui.mono.cerolynnInteractiveSink

@Composable
@OptIn(ExperimentalMaterial3Api::class) fun FeatureWorkspaceScreen(
    feature: FeatureCardItem,
    viewModel: HomePageComponent.ViewModel,
    onBack: () -> Unit
) {
    val handleBack = {
        CerolynnTransitionController.triggerBlurTransition()
        onBack()
    }
    BackHandler { handleBack() }

    val queue by viewModel.imageQueueFlow.collectAsStateWithLifecycle()
    val selectedState by viewModel.selectedImageFlow.collectAsStateWithLifecycle()
    val selectedModel by viewModel.selectedUpscalingModelFlow.collectAsStateWithLifecycle()
    val selectedFormat by viewModel.selectedOutputFormatFlow.collectAsStateWithLifecycle()

    var isLargePreview by remember { mutableStateOf(true) }
    var showOptionsDialog by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) viewModel.loadMultipleImages(uris)
    }

    val activeIndex = remember(queue, selectedState) {
        val currentFile = (selectedState as? DataState.Success)?.data?.tempFile
        queue.indexOfFirst { it.tempFile == currentFile }.let { if (it >= 0) it else 0 }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = handleBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Kembali")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(feature.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        text = if (queue.isEmpty()) "Pilih gambar untuk memulai" else "${queue.size} gambar siap diproses",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (queue.isNotEmpty()) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.cerolynnInteractiveSink(sinkScale = 0.92f, delayBeforeActionMs = 60L) {
                            isLargePreview = !isLargePreview
                        }
                    ) {
                        Text(
                            text = if (isLargePreview) "☰ Kecil" else "⛶ Besar",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.cerolynnInteractiveSink(sinkScale = 0.94f, delayBeforeActionMs = 70L) {
                        showOptionsDialog = true
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(painterResource(id = R.drawable.ic_sliders_24), contentDescription = null, modifier = Modifier.size(18.dp))
                        Column {
                            Text("Pilihan", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            val modelTag = if (selectedModel.name.contains("ANIME")) "Anime" else "Foto HD"
                            Text(
                                text = "x${selectedModel.scale} Piksel • $modelTag • ${selectedFormat.formatName}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                val hasImages = queue.isNotEmpty()
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (hasImages) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                        .cerolynnInteractiveSink(sinkScale = 0.94f, delayBeforeActionMs = 85L) {
                            if (hasImages) viewModel.upscaleQueue() else picker.launch("image/*")
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (hasImages) "✦ Tingkatkan (${queue.size})" else "✦ Pilih Gambar",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (hasImages) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            if (queue.isEmpty()) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, feature.accentColor.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                        .cerolynnInteractiveSink(sinkScale = 0.95f, delayBeforeActionMs = 80L) {
                            picker.launch("image/*")
                        }
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Ketuk untuk Memilih Gambar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Mendukung banyak gambar sekaligus (Batch)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else if (isLargePreview) {
                LargePreviewWorkspaceView(
                    queue = queue,
                    activeIndex = activeIndex,
                    model = selectedModel,
                    defaultAccent = feature.accentColor,
                    onSelectIndex = { viewModel.selectImageFromQueue(it) },
                    onRemoveIndex = { viewModel.removeImageFromQueue(it) },
                    onAddMoreClick = { picker.launch("image/*") }
                )
            } else {
                SmallQueueListView(
                    queue = queue,
                    activeIndex = activeIndex,
                    model = selectedModel,
                    accentColor = feature.accentColor,
                    onSelectIndex = { viewModel.selectImageFromQueue(it) },
                    onRemoveIndex = { viewModel.removeImageFromQueue(it) },
                    onAddMoreClick = { picker.launch("image/*") }
                )
            }
        }
    }

    if (showOptionsDialog) {
        MonoAlertDialog(
            onDismissRequest = { showOptionsDialog = false },
            title = { Text("Pilihan Model & Format") },
            content = { dialogPadding, _ ->
                Column(modifier = Modifier.padding(dialogPadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Model AI", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    UpscalingModel.values().forEach { model ->
                        val active = model == selectedModel
                        val label = if (model.name.contains("ANIME")) "Anime & Ilustrasi (x${model.scale})" else "Foto Realis HD (x${model.scale})"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable {
                                    CerolynnTransitionController.triggerBlurTransition()
                                    viewModel.selectedUpscalingModelFlow.tryEmit(model)
                                }
                                .padding(10.dp)
                        ) {
                            Text(label, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                    Text("Format Output", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutputFormat.values().forEach { fmt ->
                            FilterChip(
                                selected = fmt == selectedFormat,
                                onClick = { viewModel.selectedOutputFormatFlow.tryEmit(fmt) },
                                label = { Text(fmt.formatName) }
                            )
                        }
                    }
                }
            },
            buttons = { MonoCloseDialogButton { showOptionsDialog = false } }
        )
    }
}
