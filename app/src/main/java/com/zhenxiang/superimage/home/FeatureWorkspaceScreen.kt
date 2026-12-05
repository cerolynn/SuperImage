package com.zhenxiang.superimage.home

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arkivanov.essenty.lifecycle.ext.collectAsStateWithLifecycle
import com.zhenxiang.superimage.R
import com.zhenxiang.superimage.shared.model.DataState
import com.zhenxiang.superimage.shared.model.OutputFormat
import com.zhenxiang.superimage.ui.mono.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeatureWorkspaceScreen(
    feature: FeatureCardItem,
    viewModel: HomePageComponent.ViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val handleBack = {
        CerolynnTransitionController.runTransition(scope) { onBack() }
    }
    BackHandler { handleBack() }

    val availableBrains = remember(feature.id) { AiBrainRegistry.brainsForFeature(feature.id) }
    var activeBrain by remember(feature.id) { mutableStateOf(availableBrains.first()) }
    var appSettings by remember { mutableStateOf(CerolynnPrefsRepository.loadAppSettings(context)) }

    val queue by viewModel.imageQueueFlow.collectAsStateWithLifecycle()
    val selectedState by viewModel.selectedImageFlow.collectAsStateWithLifecycle()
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
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .cerolynnStaggeredEntrance(index = 0, triggerKey = feature.id),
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
                        modifier = Modifier.cerolynnInteractiveSink(sinkScale = 0.92f, delayBeforeActionMs = 50L) {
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
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .cerolynnStaggeredEntrance(index = 2, triggerKey = feature.id),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.cerolynnInteractiveSink(sinkScale = 0.94f, delayBeforeActionMs = 60L) {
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
                            val speedLabel = when (appSettings.speedPreset) {
                                0 -> "Rendah"
                                1 -> "Sedang"
                                else -> "Cepat"
                            }
                            val fmtLabel = if (activeBrain.engineType == AiEngineType.BG_REMOVER_LOCAL) "PNG" else selectedFormat.formatName
                            Text(
                                text = "${activeBrain.badge} • $speedLabel • $fmtLabel",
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
                        .clip(CircleShape)
                        .background(if (hasImages) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                        .cerolynnWhiteBeamSheen(autoSweepIntervalMs = 3400L)
                        .cerolynnInteractiveSink(sinkScale = 0.94f, delayBeforeActionMs = 75L) {
                            if (hasImages) {
                                CerolynnProgressLock.activeStatusVerb.value = feature.statusVerb
                                CerolynnProgressLock.unlockFromNotification()
                                viewModel.upscaleQueue()
                            } else {
                                picker.launch("image/*")
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (hasImages) "✦ Proses (${queue.size})" else "✦ Pilih Gambar",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (hasImages) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .cerolynnStaggeredEntrance(index = 1, triggerKey = feature.id),
            contentAlignment = Alignment.Center
        ) {
            if (queue.isEmpty()) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, feature.accentColor.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                        .cerolynnInteractiveSink(sinkScale = 0.95f, delayBeforeActionMs = 70L) {
                            picker.launch("image/*")
                        }
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Ketuk untuk Memilih Gambar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Mendukung banyak gambar sekaligus (Batch)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                AnimatedContent(
                    targetState = isLargePreview,
                    transitionSpec = { (fadeIn(tween(220)) + scaleIn(tween(220), 0.95f)) togetherWith (fadeOut(tween(170)) + scaleOut(tween(170), 0.96f)) },
                    label = "previewSwitch"
                ) { large ->
                    if (large) {
                        LargePreviewWorkspaceView(queue = queue, activeIndex = activeIndex, activeBrain = activeBrain, defaultAccent = feature.accentColor, onSelectIndex = { viewModel.selectImageFromQueue(it) }, onRemoveIndex = { viewModel.removeImageFromQueue(it) }, onAddMoreClick = { picker.launch("image/*") })
                    } else {
                        SmallQueueListView(queue = queue, activeIndex = activeIndex, activeBrain = activeBrain, accentColor = feature.accentColor, onSelectIndex = { viewModel.selectImageFromQueue(it) }, onRemoveIndex = { viewModel.removeImageFromQueue(it) }, onAddMoreClick = { picker.launch("image/*") })
                    }
                }
            }
        }
    }

    if (showOptionsDialog) {
        val lowRam = remember { isLowRamDevice(context) }
        MonoAlertDialog(
            onDismissRequest = { showOptionsDialog = false },
            title = { Text("Pilihan Otak AI & Kecepatan") },
            content = { dialogPadding, _ ->
                Column(
                    modifier = Modifier.padding(dialogPadding).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Otak AI Tersedia (${feature.title})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    availableBrains.forEach { brain ->
                        val active = brain.id == activeBrain.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    CerolynnTransitionController.triggerBlurTransition()
                                    activeBrain = brain
                                    brain.esrganModel?.let { viewModel.selectedUpscalingModelFlow.tryEmit(it) }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = brain.displayName,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(brain.badge, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Text("Kecepatan Proses & Beban RAM", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    val speedNames = listOf("Rendah (Aman 4GB)", "Sedang", "Cepat")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        speedNames.forEachIndexed { idx, label ->
                            val selected = appSettings.speedPreset == idx
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        val updated = appSettings.copy(speedPreset = idx)
                                        appSettings = updated
                                        CerolynnPrefsRepository.saveAppSettings(context, updated)
                                    }
                            ) {
                                Box(modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    if (appSettings.speedPreset >= 1) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Image(painter = painterResource(id = R.drawable.ic_cerolynn_warning), contentDescription = "Peringatan RAM", contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)))
                                Text(
                                    text = if (lowRam) "Perangkat terdeteksi memiliki RAM ≤ 4 GB! Mode Sedang/Cepat memakai memori tinggi dan berisiko membuat HP restart paksa. Disarankan memakai mode Rendah."
                                    else "Mode Cepat memaksimalkan resolusi pemrosesan dan penggunaan RAM.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    if (activeBrain.engineType != AiEngineType.BG_REMOVER_LOCAL) {
                        Text("Format Output", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutputFormat.values().forEach { fmt ->
                                val active = fmt == selectedFormat
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        width = if (active) 1.5.dp else 1.dp,
                                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier.clickable { viewModel.selectedOutputFormatFlow.tryEmit(fmt) }
                                ) {
                                    Text(
                                        text = fmt.formatName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            buttons = { MonoCloseDialogButton { showOptionsDialog = false } }
        )
    }
}
