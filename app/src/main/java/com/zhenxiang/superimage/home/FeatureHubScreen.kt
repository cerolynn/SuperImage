package com.zhenxiang.superimage.home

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
import com.zhenxiang.superimage.ui.mono.CerolynnTransitionController
import com.zhenxiang.superimage.ui.mono.MonoAlertDialog
import com.zhenxiang.superimage.ui.mono.MonoCancelDialogButton
import com.zhenxiang.superimage.ui.mono.cerolynnInteractiveSink
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeatureHubScreen(
    navigation: StackNavigation<RootComponent.Config>,
    onFeatureSelected: (FeatureCardItem) -> Unit
) {
    val context = LocalContext.current
    var headerConfig by remember { mutableStateOf(CerolynnPrefsRepository.loadHomeHeaderConfig(context)) }
    var categories by remember { mutableStateOf(CerolynnPrefsRepository.loadCategories(context)) }
    var selectedCategory by remember { mutableStateOf("Semua") }
    var features by remember { mutableStateOf(CerolynnPrefsRepository.loadFeatures(context)) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var editingFeature by remember { mutableStateOf<FeatureCardItem?>(null) }

    // Muat ulang konfigurasi beranda tiap kali kembali dari Settings
    LaunchedEffect(Unit) {
        headerConfig = CerolynnPrefsRepository.loadHomeHeaderConfig(context)
        features = CerolynnPrefsRepository.loadFeatures(context)
    }

    val filteredFeatures = remember(selectedCategory, features) {
        if (selectedCategory == "Semua") features
        else features.filter { it.defaultCategories.contains(selectedCategory) }
    }
    val pairedRows = remember(filteredFeatures) { filteredFeatures.chunked(2) }
    val listState = rememberLazyListState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CerolynnHubTopBar(
                headerConfig = headerConfig,
                onSettingsClick = {
                    CerolynnTransitionController.triggerBlurTransition()
                    navigation.push(RootComponent.Config.Settings)
                }
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(categories) { category ->
                    CategoryBubbleChip(label = category, selected = selectedCategory == category) {
                        selectedCategory = category
                    }
                }
                item {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.cerolynnInteractiveSink(sinkScale = 0.92f, delayBeforeActionMs = 60L) {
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

            if (pairedRows.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Belum ada fitur di kategori \"$selectedCategory\". Ketuk ikon gerigi di pojok kanan atas kartu fitur untuk mengaturnya.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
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
                                .graphicsLayer { scaleX = curveScale; scaleY = curveScale },
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { feature ->
                                GridFeatureSquareCard(
                                    feature = feature,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        CerolynnTransitionController.triggerBlurTransition()
                                        onFeatureSelected(feature)
                                    },
                                    onOpenGearSettings = { editingFeature = feature }
                                )
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddCategoryDialog) {
        AddCategoryDialog(
            onDismiss = { showAddCategoryDialog = false },
            onConfirm = { newCategory ->
                categories = CerolynnPrefsRepository.addCategory(context, newCategory)
                selectedCategory = newCategory.trim()
                showAddCategoryDialog = false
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
private fun AddCategoryDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    MonoAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Kategori Baru") },
        content = { padding, _ ->
            Column(modifier = Modifier.padding(padding)) {
                Text("Buat gelembung kategori baru untuk mengelompokkan kartu fitur.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, placeholder = { Text("Contoh: Favorit, Klien...") }, modifier = Modifier.fillMaxWidth())
            }
        },
        buttons = {
            MonoCancelDialogButton(onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            Button(onClick = { if (text.isNotBlank()) onConfirm(text) }, enabled = text.isNotBlank()) { Text("Simpan") }
        }
    )
}
