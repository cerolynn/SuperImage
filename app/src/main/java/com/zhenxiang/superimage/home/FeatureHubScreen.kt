package com.zhenxiang.superimage.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.push
import com.zhenxiang.superimage.navigation.RootComponent
import com.zhenxiang.superimage.ui.mono.MonoAlertDialog
import com.zhenxiang.superimage.ui.mono.MonoCancelDialogButton
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeatureHubScreen(
    navigation: StackNavigation<RootComponent.Config>,
    onFeatureSelected: (FeatureCardItem) -> Unit
) {
    val context = LocalContext.current
    var categories by remember { mutableStateOf(FeatureHubRepository.loadCategories(context)) }
    var selectedCategory by remember { mutableStateOf("Semua") }
    var featureCategoryMap by remember { mutableStateOf(FeatureHubRepository.loadFeatureCategoryMap(context)) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var editingFeatureCategories by remember { mutableStateOf<FeatureCardItem?>(null) }

    val filteredFeatures = remember(selectedCategory, featureCategoryMap) {
        if (selectedCategory == "Semua") FeatureHubRepository.builtInFeatures
        else FeatureHubRepository.builtInFeatures.filter { featureCategoryMap[it.id]?.contains(selectedCategory) == true }
    }
    val listState = rememberLazyListState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { CerolynnHubTopBar(onSettingsClick = { navigation.push(RootComponent.Config.Settings) }) },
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
                    CategoryBubbleChip(label = category, selected = selectedCategory == category) { selectedCategory = category }
                }
                item {
                    Surface(
                        onClick = { showAddCategoryDialog = true },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Tambah Kategori", modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                            Text("Kategori", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            if (filteredFeatures.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Belum ada fitur di kategori \"$selectedCategory\". Ketuk ikon label di pojok kartu fitur untuk menambahkannya.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    itemsIndexed(filteredFeatures, key = { _, item -> item.id }) { index, feature ->
                        val bookCurveFactor by remember {
                            derivedStateOf {
                                val layoutInfo = listState.layoutInfo
                                val visibleItem = layoutInfo.visibleItemsInfo.find { it.index == index }
                                if (visibleItem == null || layoutInfo.viewportEndOffset == 0) 0f
                                else {
                                    val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
                                    val itemCenter = visibleItem.offset + (visibleItem.size / 2f)
                                    abs(((itemCenter - viewportCenter) / viewportCenter).coerceIn(-1.2f, 1.2f))
                                }
                            }
                        }
                        val curveScale = (1f - (bookCurveFactor * 0.055f)).coerceIn(0.92f, 1f)
                        val curveAlpha = (1f - (bookCurveFactor * 0.16f)).coerceIn(0.80f, 1f)
                        val curveOffsetX = bookCurveFactor * 10f

                        GlowingBookFeatureCard(
                            feature = feature,
                            assignedCategories = featureCategoryMap[feature.id] ?: emptySet(),
                            modifier = Modifier.graphicsLayer {
                                scaleX = curveScale; scaleY = curveScale; alpha = curveAlpha; translationX = curveOffsetX; rotationZ = 0f
                            },
                            onClick = { onFeatureSelected(feature) },
                            onEditCategoriesClick = { editingFeatureCategories = feature }
                        )
                    }
                }
            }
        }
    }

    if (showAddCategoryDialog) {
        AddCategoryDialog(
            onDismiss = { showAddCategoryDialog = false },
            onConfirm = { newCategory ->
                categories = FeatureHubRepository.addCategory(context, newCategory)
                selectedCategory = newCategory.trim()
                showAddCategoryDialog = false
            }
        )
    }

    editingFeatureCategories?.let { targetFeature ->
        AssignFeatureCategoryDialog(
            feature = targetFeature,
            allCategories = categories.filterNot { it == "Semua" },
            currentAssigned = featureCategoryMap[targetFeature.id] ?: emptySet(),
            onDismiss = { editingFeatureCategories = null },
            onSave = { updatedSet ->
                featureCategoryMap = FeatureHubRepository.saveFeatureCategories(context, targetFeature.id, updatedSet)
                editingFeatureCategories = null
            }
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class) private fun AddCategoryDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    MonoAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Kategori Baru") },
        content = { padding, _ ->
            Column(modifier = Modifier.padding(padding)) {
                Text("Buat gelembung kategori baru untuk mengelompokkan fitur.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

@Composable
private fun AssignFeatureCategoryDialog(
    feature: FeatureCardItem,
    allCategories: List<String>,
    currentAssigned: Set<String>,
    onDismiss: () -> Unit,
    onSave: (Set<String>) -> Unit
) {
    var selectedSet by remember { mutableStateOf(currentAssigned) }
    MonoAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Atur Kategori Fitur") },
        content = { padding, _ ->
            Column(modifier = Modifier.padding(padding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Pilih kategori untuk \"${feature.title}\":", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                allCategories.forEach { cat ->
                    val checked = selectedSet.contains(cat)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .clickable { selectedSet = if (checked) selectedSet - cat else selectedSet + cat }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(cat, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        if (checked) Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        },
        buttons = {
            MonoCancelDialogButton(onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            Button(onClick = { onSave(selectedSet) }) { Text("Terapkan") }
        }
    )
}
