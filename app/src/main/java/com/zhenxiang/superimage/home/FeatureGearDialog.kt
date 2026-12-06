package com.zhenxiang.superimage.home

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.zhenxiang.superimage.ui.mono.*
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeatureGearCustomizeDialog(
    feature: FeatureCardItem,
    allCategories: List<String>,
    onDismiss: () -> Unit,
    onSave: (FeatureCardItem) -> Unit,
    onResetDefault: () -> Unit
) {
    var title by remember { mutableStateOf(feature.title) }
    var subtitle by remember { mutableStateOf(feature.subtitle) }
    var selectedTag by remember { mutableStateOf(feature.tagText.ifBlank { "Tidak Ada" }) }
    var statusVerb by remember { mutableStateOf(feature.statusVerb) }
    var coverPath by remember { mutableStateOf(feature.customCoverPath) }
    var sheenEnabled by remember { mutableStateOf(feature.sheenEnabled) }
    var sheenColorHex by remember { mutableStateOf(feature.sheenColorHex) }
    val selectedCats = remember { mutableStateListOf<String>().apply { addAll(feature.defaultCategories.filterNot { it == "Semua" }) } }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) pendingCropUri = uri
    }

    var showDeferredSections by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(70L); showDeferredSections = true }

    MonoAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Atur Kartu Fitur") },
        content = { padding, _ ->
            Column(modifier = Modifier.padding(padding).heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("1. Nama Fitur", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = title, onValueChange = { title = it }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Text("2. Deskripsi Singkat", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, maxLines = 2, modifier = Modifier.fillMaxWidth())

                if (showDeferredSections) {
Text("3. Pilihan Tag Kiri Atas", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CerolynnPrefsRepository.availableTags.chunked(3).forEach { rowTags ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            rowTags.forEach { tag ->
                                val active = selectedTag.equals(tag, ignoreCase = true)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.weight(1f).clickable { selectedTag = tag }
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                        Text(tag, style = MaterialTheme.typography.labelMedium, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal, color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                    }
                }

                Text("4. Foto Sampul Fitur (Rasio 1:1)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(feature.accentColor.copy(alpha = 0.22f)).border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!coverPath.isNullOrBlank() && File(coverPath!!).exists()) {
                            AsyncImage(model = File(coverPath!!), contentDescription = "Pratinjau Sampul", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else {
                            Text("1:1", style = MaterialTheme.typography.labelSmall, color = feature.accentColor, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(onClick = { imagePicker.launch("image/*") }, modifier = Modifier.weight(1f)) {
                        Text(if (coverPath == null) "Pilih Foto" else "Ganti Foto")
                    }
                    if (coverPath != null) TextButton(onClick = { coverPath = null }) { Text("Reset") }
                }

                Text("5. Efek Kilau Kartu", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("Ada" to true, "Tidak Ada" to false).forEach { (lbl, valBool) ->
                        val act = sheenEnabled == valBool
                        Surface(shape = RoundedCornerShape(10.dp), color = if (act) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, if (act) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline), modifier = Modifier.weight(1f).clickable { sheenEnabled = valBool }) {
                            Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) { Text(lbl, style = MaterialTheme.typography.labelMedium, fontWeight = if (act) FontWeight.Bold else FontWeight.Normal, color = if (act) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface) }
                        }
                    }
                }
                if (sheenEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CerolynnPrefsRepository.availableSheenColors.forEach { (_, hexVal) ->
                            val picked = sheenColorHex == hexVal
                            Box(modifier = Modifier.size(30.dp).clip(CircleShape).background(Color(hexVal)).border(if (picked) 2.5.dp else 1.dp, if (picked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape).clickable { sheenColorHex = hexVal })
                        }
                    }
                }
                Text("6. Teks Status Notifikasi", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = statusVerb, onValueChange = { statusVerb = it }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Text("7. Kategori Fitur", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                allCategories.forEach { cat ->
                    val checked = selectedCats.contains(cat)
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (checked) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant).clickable { if (checked) selectedCats.remove(cat) else selectedCats.add(cat) }.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(cat, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        if (checked) Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    }
                }

                TextButton(onClick = onResetDefault, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Reset Semua ke Pengaturan Default", color = MaterialTheme.colorScheme.error)
                }
            
}
}
        },
        buttons = {
            MonoCancelDialogButton(onClick = onDismiss)
            Spacer(modifier = Modifier.width(8.dp))
            Button(onClick = {
                onSave(feature.copy(title = title.trim().ifBlank { feature.title }, subtitle = subtitle.trim().ifBlank { feature.subtitle }, tagText = selectedTag, defaultCategories = (listOf("Semua") + selectedCats).distinct(), customCoverPath = coverPath, statusVerb = statusVerb.trim().ifBlank { feature.statusVerb }, sheenEnabled = sheenEnabled, sheenColorHex = sheenColorHex))
            }) { Text("Simpan") }
        }
    )

    pendingCropUri?.let { uri ->
        SquareImageCropperDialog(sourceUri = uri, onDismiss = { pendingCropUri = null }, onConfirmCropped = { coverPath = it; pendingCropUri = null })
    }
}
