package com.zhenxiang.superimage.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.router.stack.pop
import com.zhenxiang.superimage.BuildConfig
import com.zhenxiang.superimage.R
import com.zhenxiang.superimage.home.CerolynnPrefsRepository
import com.zhenxiang.superimage.home.SquareCropDialog
import com.zhenxiang.superimage.ui.daynight.DayNightMode
import com.zhenxiang.superimage.ui.mono.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsPage(component: SettingsPageComponent) {
    val context = LocalContext.current
    BackHandler {
        CerolynnTransitionController.triggerBlurTransition()
        component.navigation.pop()
    }

    var showLicenseDialog by remember { mutableStateOf(false) }
    var showHomescreenDialog by remember { mutableStateOf(false) }
    var showFolderDialog by remember { mutableStateOf(false) }
    var headerConfig by remember { mutableStateOf(CerolynnPrefsRepository.loadHomeHeaderConfig(context)) }
    var currentFolder by remember { mutableStateOf(CerolynnPrefsRepository.getOutputFolderName(context)) }

    Scaffold(
        topBar = { TopBar(component.navigation) },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { padding ->
        LazyColumn(modifier = Modifier.padding(padding)) {
            item {
                SelectionPreferenceItem(
                    state = component.viewModel.themeMode,
                    mapToString = { stringResource(id = (DayNightMode.fromId(it) ?: DayNightMode.AUTO).stringRes) },
                    values = DayNightMode.VALUES.toList(),
                    valueToString = { stringResource(id = it.stringRes) },
                    leadingIcon = {
                        if ((DayNightMode.fromId(it) ?: DayNightMode.AUTO).lightMode) {
                            Icon(painter = painterResource(id = R.drawable.ic_sun_24), contentDescription = stringResource(id = R.string.light_label))
                        } else {
                            Icon(painter = painterResource(id = R.drawable.ic_moon_stars_24), contentDescription = stringResource(id = R.string.dark_label))
                        }
                    },
                    label = { Text(stringResource(id = R.string.theme_title)) }
                )
            }
            item {
                ListItem(
                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                    label = { Text("Homescreen") },
                    content = { Text("${headerConfig.appTitle} • ${headerConfig.appSubtitle}") }
                ) {
                    showHomescreenDialog = true
                }
            }
            item {
                ListItem(
                    leadingIcon = { Icon(painterResource(id = R.drawable.outline_photo_size_select_large_24), contentDescription = null) },
                    label = { Text("Folder Tujuan Hasil Media") },
                    content = { Text("Pictures/$currentFolder") }
                ) {
                    showFolderDialog = true
                }
            }
            item {
                ListItem(
                    leadingIcon = { Icon(Icons.Default.List, contentDescription = null) },
                    label = { Text("Lisensi & Hak Cipta") },
                    content = { Text("Ketentuan sumber terbuka GNU GPLv3 & atribusi pengembang awal") }
                ) {
                    showLicenseDialog = true
                }
            }
            item {
                ListItem(
                    leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                    label = { Text(stringResource(id = R.string.version_title)) },
                    content = { Text(BuildConfig.VERSION_NAME) }
                )
            }
        }
    }

    if (showHomescreenDialog) {
        var titleInput by remember { mutableStateOf(headerConfig.appTitle) }
        var subInput by remember { mutableStateOf(headerConfig.appSubtitle) }
        var logoPath by remember { mutableStateOf(headerConfig.customLogoPath) }
        var pendingCropUri by remember { mutableStateOf<Uri?>(null) }

        val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                if (CerolynnPrefsRepository.checkUriSizeWithinLimit(context, uri)) {
                    pendingCropUri = uri
                } else {
                    Toast.makeText(context, "Ukuran logo maksimal 100 MB!", Toast.LENGTH_LONG).show()
                }
            }
        }

        MonoAlertDialog(
            onDismissRequest = { showHomescreenDialog = false },
            title = { Text("Kustomisasi Homescreen") },
            content = { dialogPadding, _ ->
                Column(modifier = Modifier.padding(dialogPadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Nama Utama (Kiri Atas)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(value = titleInput, onValueChange = { titleInput = it }, singleLine = true, modifier = Modifier.fillMaxWidth())

                    Text("Penjelasan Singkat", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(value = subInput, onValueChange = { subInput = it }, singleLine = true, modifier = Modifier.fillMaxWidth())

                    Text("Logo Kiri Atas (Crop 1:1)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { logoPicker.launch("image/*") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                            Text("Pilih Foto Logo")
                        }
                        OutlinedButton(
                            onClick = {
                                headerConfig = CerolynnPrefsRepository.resetHomeHeaderConfig(context)
                                titleInput = headerConfig.appTitle
                                subInput = headerConfig.appSubtitle
                                logoPath = null
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Reset")
                        }
                    }
                }
            },
            buttons = {
                MonoCancelDialogButton { showHomescreenDialog = false }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = {
                    val updated = headerConfig.copy(appTitle = titleInput, appSubtitle = subInput, customLogoPath = logoPath)
                    CerolynnPrefsRepository.saveHomeHeaderConfig(context, updated)
                    headerConfig = CerolynnPrefsRepository.loadHomeHeaderConfig(context)
                    showHomescreenDialog = false
                }) { Text("Simpan") }
            }
        )

        pendingCropUri?.let { uri ->
            SquareCropDialog(
                imageUri = uri,
                targetFileName = "home_logo_${System.currentTimeMillis()}",
                onDismiss = { pendingCropUri = null },
                onCropped = { savedPath, _, _ ->
                    logoPath = savedPath
                    pendingCropUri = null
                }
            )
        }
    }

    if (showFolderDialog) {
        var folderInput by remember { mutableStateOf(currentFolder) }
        MonoAlertDialog(
            onDismissRequest = { showFolderDialog = false },
            title = { Text("Folder Tujuan Penyimpanan") },
            content = { dialogPadding, _ ->
                Column(modifier = Modifier.padding(dialogPadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Semua hasil gambar akan disimpan ke folder Pictures/<Nama Folder>", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(value = folderInput, onValueChange = { folderInput = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    TextButton(onClick = { folderInput = CerolynnPrefsRepository.DEFAULT_OUTPUT_FOLDER }) {
                        Text("Kembalikan ke Default (Cerolynn AI)")
                    }
                }
            },
            buttons = {
                MonoCancelDialogButton { showFolderDialog = false }
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = {
                    CerolynnPrefsRepository.setOutputFolderName(context, folderInput)
                    currentFolder = CerolynnPrefsRepository.getOutputFolderName(context)
                    showFolderDialog = false
                }) { Text("Simpan") }
            }
        )
    }

    if (showLicenseDialog) {
        LicenseAndCopyrightDialog(onDismissRequest = { showLicenseDialog = false })
    }
}

@Composable
private fun LicenseAndCopyrightDialog(onDismissRequest: () -> Unit) {
    MonoAlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text("Lisensi & Hak Cipta") },
        content = { padding, _ ->
            Column(
                modifier = Modifier.weight(1f, false).verticalScroll(rememberScrollState()).padding(padding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Cerolynn AI (Versi 1.0.0)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Dikembangkan dan dimodifikasi oleh Cerolynn sebagai ruang kerja kreatif dan AI lokal berfokus privasi.", style = MaterialTheme.typography.bodyMedium)
                Text("Atribusi Pembuat Awal", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("Perangkat lunak ini dibangun di atas fondasi kode sumber terbuka (open-source) yang awalnya dibuat dan dipublikasikan oleh Zhenxiang (Lucchetto) sebelum dimodifikasi menjadi Cerolynn AI.", style = MaterialTheme.typography.bodyMedium)
                Text("Lisensi GNU General Public License v3.0 (GPLv3)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("Aplikasi ini didistribusikan di bawah ketentuan lisensi GNU GPLv3 dan disediakan sebagaimana adanya tanpa jaminan apa pun.", style = MaterialTheme.typography.bodyMedium)
            }
        },
        buttons = { MonoCloseDialogButton(onDismissRequest) }
    )
}

@Composable
private fun TopBar(navigation: com.arkivanov.decompose.router.stack.StackNavigation<com.zhenxiang.superimage.navigation.RootComponent.Config>) = MonoAppBar(
    title = { Text(stringResource(id = R.string.settings)) },
    leadingIcon = {
        IconButton(onClick = {
            CerolynnTransitionController.triggerBlurTransition()
            navigation.pop()
        }) {
            Icon(
                painter = painterResource(id = R.drawable.ic_arrow_back_24),
                contentDescription = stringResource(id = R.string.back)
            )
        }
    }
)
