package com.zhenxiang.superimage.home

import coil.imageLoader

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.filled.Delete
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.push
import com.zhenxiang.superimage.navigation.RootComponent
import com.zhenxiang.superimage.ui.mono.*
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeatureHubScreen(
    navigation: StackNavigation<RootComponent.Config>,
    isHubVisible: Boolean = true,
    externalRefreshPulse: Int = 0,
    onFeatureSelected: (FeatureCardItem) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var headerConfig by remember { mutableStateOf(CerolynnPrefsRepository.loadHomeHeaderConfig(context)) }
    var appSettings by remember { mutableStateOf(CerolynnPrefsRepository.loadAppSettings(context)) }
    var categories by remember { mutableStateOf(CerolynnPrefsRepository.loadCategories(context)) }
    var selectedCategory by remember { mutableStateOf("Semua") }
    var features by remember { mutableStateOf(CerolynnPrefsRepository.loadFeatures(context)) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var categoryToDelete by remember { mutableStateOf<String?>(null) }
    var editingFeature by remember { mutableStateOf<FeatureCardItem?>(null) }
    var refreshTrigger by remember { mutableStateOf(0) }
    val hubExiting = CerolynnTransitionController.isExiting
    LaunchedEffect(externalRefreshPulse) { if (externalRefreshPulse > 0) refreshTrigger++ }

    var wasHubVisible by remember { mutableStateOf(isHubVisible) }
    LaunchedEffect(isHubVisible) {
        if (isHubVisible && !wasHubVisible) refreshTrigger++
        wasHubVisible = isHubVisible
    }
    LaunchedEffect(CerolynnPrefsRepository.headerRevision) { headerConfig = CerolynnPrefsRepository.loadHomeHeaderConfig(context) }
    LaunchedEffect(CerolynnPrefsRepository.categoriesRevision) { categories = CerolynnPrefsRepository.loadCategories(context) }
    LaunchedEffect(CerolynnPrefsRepository.featuresRevision) { features = CerolynnPrefsRepository.loadFeatures(context) }
    val settingsRev = CerolynnPrefsRepository.settingsRevision
    LaunchedEffect(settingsRev) {
        appSettings = CerolynnPrefsRepository.loadAppSettings(context)
        appSettings = CerolynnPrefsRepository.loadAppSettings(context)
        categories = CerolynnPrefsRepository.loadCategories(context)
        features = CerolynnPrefsRepository.loadFeatures(context)
    }

    val filteredFeatures = remember(selectedCategory, features) {
        if (selectedCategory == "Semua") features
        else features.filter { it.defaultCategories.contains(selectedCategory) }
    }
    val columns = headerConfig.gridColumns.coerceIn(2, 5)
    val pairedRows = remember(filteredFeatures, columns) { filteredFeatures.chunked(columns) }
    val listState = rememberLazyListState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Box(modifier = Modifier.cerolynnStaggeredEntrance(index = 0, triggerKey = refreshTrigger, isExiting = hubExiting)) {
                CerolynnHubTopBar(
                    headerConfig = headerConfig,
                    onRefreshClick = {
                        CerolynnPrefsRepository.invalidateCache()
                        runCatching { context.imageLoader.memoryCache?.clear() }
                        headerConfig = CerolynnPrefsRepository.loadHomeHeaderConfig(context)
                        appSettings = CerolynnPrefsRepository.loadAppSettings(context)
                        categories = CerolynnPrefsRepository.loadCategories(context)
                        features = CerolynnPrefsRepository.loadFeatures(context)
                        refreshTrigger++
                        CerolynnTransitionController.triggerBlurTransition()
                    },
                    onSettingsClick = {
                        CerolynnTransitionController.runTransition(scope) {
                            navigation.push(RootComponent.Config.Settings)
                        }
                    }
                )
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .cerolynnStaggeredEntrance(index = 1, triggerKey = refreshTrigger, isExiting = hubExiting),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(categories) { category ->
                    CategoryBubbleChip(
                        label = category,
                        selected = selectedCategory == category,
                        onLongClick = if (category != "Semua") { { categoryToDelete = category } } else null
                    ) {
                        selectedCategory = category
                    }
                }
                item {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        modifier = Modifier.cerolynnInteractiveSink(sinkScale = 0.92f, delayBeforeActionMs = 50L) {
                            showAddCategoryDialog = true
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Tambah Kategori", modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                            Text("Kategori", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (pairedRows.isEmpty()) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 24.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Belum ada fitur di kategori \"$selectedCategory\". Ketuk ikon gerigi di pojok kanan atas kartu fitur untuk mengaturnya.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    itemsIndexed(pairedRows) { rowIndex, rowItems ->
                        val bookCurveFactor by remember {
                            derivedStateOf {
                                val layoutInfo = listState.layoutInfo
                                val visibleItem = layoutInfo.visibleItemsInfo.find { it.index == rowIndex }
                                if (visibleItem == null || layoutInfo.viewportEndOffset == 0) 0f
                                else {
                                    val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
                                    val itemCenter = visibleItem.offset + (visibleItem.size / 2f)
                                    abs(((itemCenter - viewportCenter) / viewportCenter).coerceIn(-1.2f, 1.2f))
                                }
                            }
                        }
                        val curveScale = (1f - (bookCurveFactor * 0.045f)).coerceIn(0.93f, 1f)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .cerolynnStaggeredEntrance(index = rowIndex + 2, triggerKey = "$selectedCategory-$refreshTrigger", isExiting = hubExiting)
                                .graphicsLayer { scaleX = curveScale; scaleY = curveScale },
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { feature ->
                                GridFeatureSquareCard(
                                    feature = feature,
                                    frameStyle = appSettings.frameStyle,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        CerolynnTransitionController.runTransition(scope) {
                                            onFeatureSelected(feature)
                                        }
                                    },
                                    onOpenGearSettings = { editingFeature = feature }
                                )
                            }
                            repeat(columns - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Banner Live System Reactor di paling bawah daftar kartu
                item {
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .cerolynnStaggeredEntrance(index = pairedRows.size + 2, triggerKey = refreshTrigger, isExiting = hubExiting)
                    ) {
                        LiveSystemReactorBanner(
                            headerConfig = headerConfig,
                            isVisible = isHubVisible,
                            onBannerClick = {
                                val act = headerConfig.bannerClickAction.trim()
                                when {
                                    act.equals("none", ignoreCase = true) || act.isEmpty() -> Unit
                                    act.startsWith("settings:") -> {
                                        val targetRoute = act.removePrefix("settings:").ifBlank { "root" }
                                        CerolynnSettingsNavState.route = targetRoute
                                        CerolynnSettingsNavState.directEntryFromBanner = targetRoute != "root"
                                        CerolynnTransitionController.runTransition(scope) {
                                            navigation.push(RootComponent.Config.Settings)
                                        }
                                    }
                                    act.startsWith("feature:") -> {
                                        val featId = act.removePrefix("feature:")
                                        val targetFeat = features.find { it.id == featId }
                                        if (targetFeat != null) {
                                            CerolynnTransitionController.runTransition(scope) {
                                                onFeatureSelected(targetFeat)
                                            }
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddCategoryDialog) {
        AddCategoryDialog(
            existingCategories = categories.filterNot { it == "Semua" },
            onDismiss = { showAddCategoryDialog = false },
            onConfirm = { newCategory ->
                categories = CerolynnPrefsRepository.addCategory(context, newCategory)
                selectedCategory = newCategory.trim()
                showAddCategoryDialog = false
            },
            onDeleteCategory = { targetCat ->
                categories = CerolynnPrefsRepository.removeCategory(context, targetCat)
                features = CerolynnPrefsRepository.loadFeatures(context)
                if (selectedCategory.equals(targetCat, ignoreCase = true)) selectedCategory = "Semua"
            }
        )
    }

    categoryToDelete?.let { targetCat ->
        MonoAlertDialog(
            onDismissRequest = { categoryToDelete = null },
            title = { Text("Hapus Kategori?") },
            content = { padding, _ ->
                Column(modifier = Modifier.padding(padding)) {
                    Text(
                        "Kategori \"$targetCat\" akan dihapus dari daftar beranda. Kartu fitur di dalamnya tetap aman.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            buttons = {
                MonoCancelDialogButton(onClick = { categoryToDelete = null })
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        categories = CerolynnPrefsRepository.removeCategory(context, targetCat)
                        features = CerolynnPrefsRepository.loadFeatures(context)
                        if (selectedCategory.equals(targetCat, ignoreCase = true)) selectedCategory = "Semua"
                        categoryToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626), contentColor = Color.White),
                    modifier = Modifier.clip(CircleShape)
                ) { Text("Hapus") }
            }
        )
    }

    editingFeature?.let { target ->
        FeatureGearCustomizeDialog(
            feature = target,
            allCategories = categories.filterNot { it == "Semua" },
            onDismiss = { editingFeature = null },
            onSave = { updated ->
                features = CerolynnPrefsRepository.saveFeatureOverride(context, updated)
                editingFeature = null
            },
            onResetDefault = {
                features = CerolynnPrefsRepository.resetFeatureToDefault(context, target.id)
                editingFeature = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddCategoryDialog(
    existingCategories: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    onDeleteCategory: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    MonoAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kelola Kategori") },
        content = { padding, _ ->
            Column(modifier = Modifier.padding(padding).verticalScroll(rememberScrollState())) {
                Text("Buat gelembung kategori baru atau hapus kategori yang tidak terpakai.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, placeholder = { Text("Contoh: Favorit, Klien...") }, modifier = Modifier.fillMaxWidth())
                if (existingCategories.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Kategori Tersimpan (Ketuk ikon sampah untuk hapus)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        existingCategories.forEach { cat ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(cat, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                                    IconButton(onClick = { onDeleteCategory(cat) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Delete, contentDescription = "Hapus $cat", tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        buttons = {
            MonoCancelDialogButton(onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            Button(onClick = { if (text.isNotBlank()) onConfirm(text) }, enabled = text.isNotBlank(), modifier = Modifier.clip(CircleShape).cerolynnWhiteBeamSheen()) { Text("Simpan") }
        }
    )
}
