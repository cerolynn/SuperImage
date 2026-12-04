package com.zhenxiang.superimage.home

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.request.ImageRequest
import coil.transition.CrossfadeTransition
import com.arkivanov.essenty.lifecycle.ext.collectAsStateWithLifecycle
import com.zhenxiang.superimage.R
import com.zhenxiang.superimage.shared.model.DataState
import com.zhenxiang.superimage.ui.mono.BlurShadowImage
import com.zhenxiang.superimage.utils.MimeType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeatureWorkspaceScreen(
    feature: FeatureCardItem,
    viewModel: HomePageComponent.ViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val multiImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) viewModel.loadMultipleImages(uris)
    }

    val imageQueue by viewModel.imageQueueFlow.collectAsStateWithLifecycle()
    val selectedImageState by viewModel.selectedImageFlow.collectAsStateWithLifecycle()
    val selectedModel by viewModel.selectedUpscalingModelFlow.collectAsStateWithLifecycle()
    val selectedFormat by viewModel.selectedOutputFormatFlow.collectAsStateWithLifecycle()

    var compactListMode by remember { mutableStateOf(false) }
    var showOptionsDialog by remember { mutableStateOf(false) }
    val activity = LocalContext.current as Activity

    LaunchedEffect(imageQueue.size) {
        if (imageQueue.size > 2) compactListMode = true
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(painterResource(id = R.drawable.ic_arrow_back_24), contentDescription = stringResource(id = R.string.back), tint = MaterialTheme.colorScheme.onBackground)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(feature.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = if (imageQueue.isEmpty()) "Pilih satu atau banyak gambar" else "${imageQueue.size} gambar siap diproses",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (imageQueue.isNotEmpty()) {
                    Surface(
                        onClick = { compactListMode = !compactListMode },
                        shape = CircleShape,
                        color = if (compactListMode) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (compactListMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(painterResource(id = R.drawable.ic_view_list_24), contentDescription = null, modifier = Modifier.size(14.dp), tint = if (compactListMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                            Text(if (compactListMode) "Kecil" else "Besar", style = MaterialTheme.typography.labelSmall, color = if (compactListMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
            }
        },
        bottomBar = {
            WorkspaceBottomControls(
                selectedModel = selectedModel,
                selectedFormat = selectedFormat,
                imageCount = imageQueue.size,
                hasActiveImage = selectedImageState is DataState.Success,
                onOpenOptions = { showOptionsDialog = true },
                onStartUpscale = { viewModel.upscaleQueue(); viewModel.showReviewFlowConditionally(activity) }
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { padding ->

        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (imageQueue.isEmpty()) {
                Column(modifier = Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
                            .clickable { multiImagePicker.launch(MimeType.IMAGE) }
                            .padding(horizontal = 24.dp, vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(modifier = Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                                Icon(painterResource(id = R.drawable.ic_image_24), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text("Pilih Gambar untuk Diproses", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), textAlign = TextAlign.Center)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Bisa pilih 1 foto atau banyak gambar sekaligus dari galeri", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        }
                    }
                }
            } else if (compactListMode) {
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(imageQueue) { index, item ->
                        val isActive = (selectedImageState as? DataState.Success)?.data?.tempFile == item.tempFile
                        CompactImageQueueRow(index + 1, item, selectedModel, isActive, { viewModel.selectImageFromQueue(index) }, { viewModel.removeImageFromQueue(index) })
                    }
                    item {
                        OutlinedButton(onClick = { multiImagePicker.launch(MimeType.IMAGE) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tambah Gambar Lainnya")
                        }
                    }
                }
            } else {
                val crossfadeTransition = remember { CrossfadeTransition.Factory(125) }
                val activeImage = (selectedImageState as? DataState.Success)?.data ?: imageQueue.first()
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    BlurShadowImage(
                        model = ImageRequest.Builder(LocalContext.current).data(activeImage.tempFile).transitionFactory(crossfadeTransition).build(),
                        contentDescription = activeImage.fileName,
                        modifier = Modifier.weight(1f, fill = false),
                        imageModifier = Modifier.padding(bottom = 12.dp).clip(RoundedCornerShape(18.dp))
                    )
                    Text("Resolusi asli: ${activeImage.width} × ${activeImage.height}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Resolusi hasil: ${activeImage.width * selectedModel.scale} × ${activeImage.height * selectedModel.scale}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.primary)
                    if (activeImage.mayRunOutOfMemory(selectedModel)) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(stringResource(R.string.out_of_memory_warning_hint), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        itemsIndexed(imageQueue) { idx, item ->
                            MiniThumbnailChip(item, item.tempFile == activeImage.tempFile, { viewModel.selectImageFromQueue(idx) }, { viewModel.removeImageFromQueue(idx) })
                        }
                        item {
                            Box(
                                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant).border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)).clickable { multiImagePicker.launch(MimeType.IMAGE) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Tambah Gambar", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showOptionsDialog) {
        PilihanOptionsDialog(selectedModel, selectedFormat, { viewModel.selectedUpscalingModelFlow.tryEmit(it) }, { viewModel.selectedOutputFormatFlow.tryEmit(it) }, { showOptionsDialog = false })
    }
}
