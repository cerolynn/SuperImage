package com.zhenxiang.superimage.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.pop
import com.zhenxiang.superimage.BuildConfig
import com.zhenxiang.superimage.R
import com.zhenxiang.superimage.home.CerolynnPrefsRepository
import com.zhenxiang.superimage.home.SquareCropDialog
import com.zhenxiang.superimage.navigation.RootComponent
import com.zhenxiang.superimage.ui.daynight.DayNightMode
import com.zhenxiang.superimage.ui.mono.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsPage(component: SettingsPageComponent) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    BackHandler {
        CerolynnTransitionController.triggerBlurTransition()
        component.navigation.pop()
    }

    val currentThemeId by component.viewModel.themeMode.state
    val currentTheme = DayNightMode.fromId(currentThemeId) ?: DayNightMode.AUTO

    var showThemeDialog by remember { mutableStateOf(false) }
    var showHomescreenDialog by remember { mutableStateOf(false) }
    var showFolderDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    var headerConfig by remember { mutableStateOf(CerolynnPrefsRepository.loadHomeHeaderConfig(context)) }
    var currentFolder by remember { mutableStateOf(CerolynnPrefsRepository.getOutputFolderName(context)) }

    Scaffold(
        topBar = { SettingsTopBar(component.navigation) },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { padding ->
        LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
            item {
                SettingsRowItem(
                    icon = {
                        Icon(
                            painter = painterResource(
                                id = if (currentTheme.lightMode) R.drawable.ic_sun_24 else R.drawable.ic_moon_stars_24
                            ),
                            contentDescription = null
                        )
                    },
                    title = stringResource(id = R.string.theme_title),
                    subtitle = stringResource(id = currentTheme.stringRes),
                    onClick = { showThemeDialog = true }
                )
            }
            item {
                SettingsRowItem(
                    icon = { Icon(Icons.Default.Edit, contentDescription = null) },
                    title = "Homescreen",
                    subtitle = "${headerConfig.appTitle} • ${headerConfig.appSubtitle}",
                    onClick = { showHomescreenDialog = true }
                )
            }
            item {
                SettingsRowItem(
                    icon = { Icon(painterResource(id = R.drawable.outline_photo_size_select_large_24), contentDescription = null) },
                    title = "Folder Tujuan Hasil Media",
                    subtitle = "Pictures/$currentFolder",
                    onClick = { showFolderDialog = true }
                )
            }
            item {
                SettingsRowItem(
                    icon = { Icon(Icons.Default.List, contentDescription = null) },
                    title = "Tentang & Lisensi",
                    subtitle = "Cerolynn AI Studio • Informasi aplikasi",
                    onClick = { showAboutDialog = true }
                )
            }
            item {
                SettingsRowItem(
                    icon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                    title = stringResource(id = R.string.version_title),
                    subtitle = BuildConfig.VERSION_NAME
                )
            }
        }
    }

    if (showThemeDialog) {
        MonoAlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text(stringResource(id = R.string.theme_title)) },
            content = { dialogPadding, _ ->
                Column(modifier = Modifier.padding(dialogPadding)) {
                    DayNightMode.VALUES.forEach { mode ->
                        MonoRadioButton(
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(id = mode.stringRes)) },
                            selected = mode == currentTheme,
                            onClick = {
                                scope.launch { component.viewModel.themeMode.setValue(mode.id) }
                                showThemeDialog = false
                            }
                        )
                    }
                }
            },
            buttons = { MonoCloseDialogButton { showThemeDialog = false } }
        )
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

    if (showAboutDialog) {
        MonoAlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("Tentang Cerolynn AI") },
            content = { dialogPadding, _ ->
                Column(
                    modifier = Modifier.weight(1f, false).verticalScroll(rememberScrollState()).padding(dialogPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Cerolynn AI Studio (v${BuildConfig.VERSION_NAME})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Dikembangkan oleh Cerolynn sebagai ruang kerja kreatif dan pemrosesan gambar AI lokal yang cepat, fleksibel, dan sepenuhnya menjaga privasi di perangkat.", style = MaterialTheme.typography.bodyMedium)
                    Text("Perangkat lunak ini didistribusikan di bawah ketentuan lisensi sumber terbuka GNU General Public License v3.0 (GPLv3).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            buttons = { MonoCloseDialogButton { showAboutDialog = false } }
        )
    }
}

@Composable
private fun SettingsRowItem(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingsTopBar(navigation: StackNavigation<RootComponent.Config>) = MonoAppBar(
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
