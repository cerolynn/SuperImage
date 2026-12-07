package com.zhenxiang.superimage.settings
import androidx.compose.animation.core.*
import androidx.compose.animation.*

import android.app.ActivityManager
import android.content.Context
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import android.os.BatteryManager
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.*
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.arkivanov.decompose.router.stack.pop
import com.zhenxiang.superimage.BuildConfig
import com.zhenxiang.superimage.R
import com.zhenxiang.superimage.home.*
import com.zhenxiang.superimage.ui.daynight.DayNightMode
import com.zhenxiang.superimage.ui.mono.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsPage(component: SettingsPageComponent) = component.viewModel.let { viewModel ->
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var screenRoute by remember { mutableStateOf(CerolynnSettingsNavState.route) }
    var isRouteExiting by remember { mutableStateOf(false) }
    fun goTo(next: String) { if (!isRouteExiting) scope.launch { isRouteExiting = true; delay(145L); CerolynnSettingsNavState.route = next; screenRoute = next; delay(45L); isRouteExiting = false } }

    var headerConfig by remember { mutableStateOf(CerolynnPrefsRepository.loadHomeHeaderConfig(context)) }
    var appSettings by remember { mutableStateOf(CerolynnPrefsRepository.loadAppSettings(context)) }
    var currentFolder by remember { mutableStateOf(CerolynnPrefsRepository.getOutputFolderName(context)) }

    var showFolderDialog by remember { mutableStateOf(false) }
    var showVersionDialog by remember { mutableStateOf(false) }
    var showLicenseDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showResetAllDialog by remember { mutableStateOf(false) }

    val navigateBack = {
        if (CerolynnSettingsNavState.directEntryFromBanner) {
            CerolynnSettingsNavState.directEntryFromBanner = false
            CerolynnSettingsNavState.route = "root"
            CerolynnTransitionController.runTransition(scope) { component.navigation.pop() }
        } else {
            when (screenRoute) {
                "root" -> { CerolynnSettingsNavState.route = "root"; CerolynnTransitionController.runTransition(scope) { component.navigation.pop() } }
                "ui_interface", "system_info" -> goTo("root")
                else -> goTo("ui_interface")
            }
        }
    }
    BackHandler { navigateBack() }

    val topTitle = when (screenRoute) {
        "root" -> "Pengaturan"; "ui_interface" -> "UI Interface"; "system_info" -> "System Info"
        "theme" -> "Theme"; "style" -> "Global Style"; "sound" -> "Touch Sound"
        "anim" -> "Touch Animation"; "homescreen" -> "Homescreen"; "icon" -> "Icon Aplikasi"
        "transisi" -> "Transisi & Animasi"; else -> "Pengaturan"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)).padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = navigateBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Kembali") }
                Text(topTitle, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { padding ->
        LaunchedEffect(Unit) {
            if (CerolynnIconManager.reopenIconPickerOnStart) {
                CerolynnIconManager.reopenIconPickerOnStart = false
                screenRoute = "icon"
            }
        }
        val route = screenRoute
        CompositionLocalProvider(LocalCerolynnExiting provides (isRouteExiting || CerolynnTransitionController.isExiting)) {
            if (route == "icon") {
                Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                    CerolynnIconPickerPane(
                        activeIconId = appSettings.launcherIconMode,
                        onApplyIcon = { chosenId ->
                            appSettings = appSettings.copy(launcherIconMode = chosenId, customLauncherIconPath = null)
                            CerolynnPrefsRepository.saveAppSettings(context, appSettings)
                        },
                        onResetDefault = {
                            appSettings = appSettings.copy(launcherIconMode = "default", customLauncherIconPath = null)
                            CerolynnPrefsRepository.saveAppSettings(context, appSettings)
                        }
                    )
                }
            } else Column(
                modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (route) {
                    "root" -> {
                        val ramMb = remember {
                            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                            ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }.totalMem / 1048576L
                        }
                        if (ramMb <= 4600L) {
                            Surface(shape = RoundedCornerShape(16.dp), color = Color(0x26FACC15), border = BorderStroke(1.dp, Color(0xFFFACC15)), modifier = Modifier.fillMaxWidth().cerolynnStaggeredEntrance(0, route)) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Image(painter = painterResource(id = R.drawable.ic_cerolynn_warning), contentDescription = null, modifier = Modifier.size(28.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Perangkat RAM ${ramMb / 1024} GB Terdeteksi", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color(0xFFFDE047))
                                        Text("Disarankan Mode Hemat RAM dan Blur 0%–50% agar proses AI berjalan mulus tanpa force close.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }
                        SettingsNavCard(0, route, R.drawable.ic_cerolynn_ui, "UI Interface", "Theme, Global Style, Touch Sound, Homescreen, Icon, Transisi") { goTo("ui_interface") }
                        SettingsNavCard(1, route, R.drawable.ic_cerolynn_storage, "Folder Penyimpanan Hasil", "Pictures/$currentFolder") { showFolderDialog = true }
                        SettingsNavCard(2, route, R.drawable.ic_cerolynn_hardware, "System Info", "Spesifikasi perangkat, RAM, baterai & penyimpanan") { goTo("system_info") }
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
                        SettingsNavCard(3, route, R.drawable.ic_cerolynn_help, "Bantuan & Panduan", "Tips anti force close, tile size & multi-model AI") { showHelpDialog = true }
                        SettingsNavCard(4, route, R.drawable.ic_cerolynn_info, "Versi Aplikasi", "Cerolynn AI v${BuildConfig.VERSION_NAME}") { showVersionDialog = true }
                        SettingsNavCard(5, route, R.drawable.ic_cerolynn_license, "Lisensi Open Source", "Informasi lisensi komponen mesin AI") { showLicenseDialog = true }
                        Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFFDC2626), border = BorderStroke(1.dp, Color(0xFFEF4444)), modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).cerolynnStaggeredEntrance(6, route).cerolynnInteractiveSink(0.96f, 55L) { showResetAllDialog = true }) {
                            Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Image(painter = painterResource(id = R.drawable.ic_cerolynn_none), contentDescription = null, colorFilter = ColorFilter.tint(Color.White), modifier = Modifier.size(24.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Reset Semua Pengaturan", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                    Text("Kembalikan seluruh tampilan & pengaturan ke awal", style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = Color.White.copy(alpha = 0.88f), maxLines = 1)
                                }
                                Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = Color.White)
                            }
                        }
                    }
                    "ui_interface" -> {
                        val currentThemeMode by viewModel.themeMode.state
                        val themeLabel = when ((DayNightMode.VALUES.find { it.id == currentThemeMode } ?: DayNightMode.AUTO)) { DayNightMode.DAY -> "Day (Terang)"; DayNightMode.NIGHT -> "Night (Gelap)"; else -> "None (Ikuti Perangkat)" }
                        SettingsNavCard(0, route, R.drawable.ic_cerolynn_theme, "Theme", themeLabel) { goTo("theme") }
                        SettingsNavCard(1, route, R.drawable.ic_cerolynn_ui, "Global Style", "${appSettings.accentMode} • ${appSettings.frameStyle}") { goTo("style") }
                        SettingsNavCard(2, route, R.drawable.ic_cerolynn_sound, "Touch Sound", "Aktif: ${appSettings.touchSoundMode}") { goTo("sound") }
                        SettingsNavCard(3, route, R.drawable.ic_cerolynn_animasi, "Touch Animation", "${appSettings.touchAnimTemplate} • Glow ${(appSettings.touchAnimGlow * 100).toInt()}%") { goTo("anim") }
                        SettingsNavCard(4, route, R.drawable.ic_cerolynn_home, "Homescreen", "${headerConfig.title} • Grid ${headerConfig.gridColumns}x • Banner") { goTo("homescreen") }
                        SettingsNavCard(5, route, R.drawable.ic_cerolynn_apk, "Icon", "Pilih logo aplikasi & warm-up (${appSettings.launcherIconMode})") { goTo("icon") }
                        SettingsNavCard(6, route, R.drawable.ic_cerolynn_transisi, "Transisi", "Blur ${(appSettings.blurStrength * 100).toInt()}% • Animasi ${if (appSettings.entranceAnimEnabled) "Aktif" else "Mati"}") { goTo("transisi") }
                    }
                    "theme" -> {
                        val currentThemeMode by viewModel.themeMode.state
                        val modes = listOf(Triple(DayNightMode.AUTO, "None (Mengikuti Perangkat)", R.drawable.ic_cerolynn_none), Triple(DayNightMode.DAY, "Day (Mode Terang)", R.drawable.ic_cerolynn_day), Triple(DayNightMode.NIGHT, "Night (Mode Gelap)", R.drawable.ic_cerolynn_night))
                        modes.forEachIndexed { idx, (mode, label, iconRes) ->
                            val selected = currentThemeMode == mode.id
                            FullBlockSelectCard(idx, route, iconRes, label, if (selected) "Aktif sekarang" else "Ketuk untuk menerapkan", selected) {
                                scope.launch { viewModel.themeMode.setValue(mode.id) }
                            }
                        }
                    }
                    "style" -> {
                        Text("Warna Tema Global", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.cerolynnStaggeredEntrance(0, route))
                        FullBlockSelectCard(1, route, R.drawable.ic_cerolynn_none, "None (Default)", "Gunakan warna aksen standar Cerolynn AI", appSettings.accentMode == "None") {
                            appSettings = appSettings.copy(accentMode = "None"); CerolynnPrefsRepository.saveAppSettings(context, appSettings)
                        }
                        FullBlockSelectCard(2, route, R.drawable.ic_cerolynn_ui, "Custom Warna", "Pilih warna utama untuk tombol & blok pilihan aktif", appSettings.accentMode == "Custom") {
                            appSettings = appSettings.copy(accentMode = "Custom"); CerolynnPrefsRepository.saveAppSettings(context, appSettings)
                        }
                        if (appSettings.accentMode == "Custom") {
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth().cerolynnStaggeredEntrance(3, route)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Pilih Warna Pilihan", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    CerolynnPrefsRepository.customAccentSwatches.chunked(4).forEach { rowSwatches ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                            rowSwatches.forEach { (name, hex) ->
                                                val picked = appSettings.customAccentHex == hex
                                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).clickable {
                                                    appSettings = appSettings.copy(customAccentHex = hex); CerolynnPrefsRepository.saveAppSettings(context, appSettings)
                                                }.padding(vertical = 4.dp)) {
                                                    Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(Color(hex)).border(if (picked) 3.dp else 1.dp, if (picked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline, CircleShape))
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(name.split(" ").first(), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Tipe Bingkai Kartu", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.cerolynnStaggeredEntrance(4, route))
                        FullBlockSelectCard(5, route, R.drawable.ic_cerolynn_border, "Dengan Border", "Garis tepi tegas di sekeliling kartu & tombol", appSettings.frameStyle != "Polos") {
                            appSettings = appSettings.copy(frameStyle = "Cyber Border"); CerolynnPrefsRepository.saveAppSettings(context, appSettings)
                        }
                        FullBlockSelectCard(6, route, R.drawable.ic_cerolynn_blank, "Polos (Tanpa Border)", "Tampilan bersih mengandalkan bayangan halus", appSettings.frameStyle == "Polos") {
                            appSettings = appSettings.copy(frameStyle = "Polos"); CerolynnPrefsRepository.saveAppSettings(context, appSettings)
                        }
                    }
                    "sound" -> {
                        var pendingTrimAudioUri by remember { mutableStateOf<Uri?>(null) }
                        val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) pendingTrimAudioUri = uri }
                        FullBlockSelectCard(0, route, R.drawable.ic_cerolynn_none, "None", "Tanpa suara saat menekan tombol", appSettings.touchSoundMode == "None") {
                            appSettings = appSettings.copy(touchSoundMode = "None"); CerolynnPrefsRepository.saveAppSettings(context, appSettings)
                        }
                        CerolynnSoundManager.builtInSounds.forEachIndexed { i, snd ->
                            val selected = appSettings.touchSoundMode == snd.id
                            FullBlockSelectCard(i + 1, route, R.drawable.ic_cerolynn_sound, snd.label, if (selected) "Aktif • Ketuk lagi untuk tes bunyi" else "Sound bawaan • Ketuk untuk pilih & tes", selected) {
                                CerolynnSoundManager.playRaw(context, snd.resId)
                                appSettings = appSettings.copy(touchSoundMode = snd.id); CerolynnPrefsRepository.saveAppSettings(context, appSettings)
                            }
                        }
                        val customSelected = appSettings.touchSoundMode == "Custom" && !appSettings.touchSoundUri.isNullOrBlank()
                        FullBlockSelectCard(10, route, R.drawable.ic_cerolynn_sound, "Custom Audio (Maks. 1 Detik)", if (customSelected) "Aktif • Ketuk untuk tes atau ganti" else "Pilih & potong lagu/suara dari penyimpanan", customSelected) {
                            if (customSelected && appSettings.touchSoundUri != null) CerolynnSoundManager.playCustomFile(appSettings.touchSoundUri!!)
                            else audioPicker.launch("audio/*")
                        }
                        if (customSelected) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = { audioPicker.launch("audio/*") }, modifier = Modifier.weight(1f)) { Text("Ganti / Potong Ulang") }
                                OutlinedButton(onClick = {
                                    appSettings.touchSoundUri?.let { runCatching { File(it).delete() } }
                                    appSettings = appSettings.copy(touchSoundMode = "None", touchSoundUri = null)
                                    CerolynnPrefsRepository.saveAppSettings(context, appSettings)
                                }, modifier = Modifier.weight(1f)) { Text("Hapus Custom", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                        pendingTrimAudioUri?.let { uri ->
                            CerolynnAudioCropSheet(sourceUri = uri, onDismiss = { pendingTrimAudioUri = null }) { savedWav ->
                                appSettings = appSettings.copy(touchSoundMode = "Custom", touchSoundUri = savedWav)
                                CerolynnPrefsRepository.saveAppSettings(context, appSettings)
                                CerolynnSoundManager.playCustomFile(savedWav)
                                pendingTrimAudioUri = null
                            }
                        }
                    }
                    "anim" -> {
                        listOf(
                            Triple("Crystal", "Blue Archive Crystal", "Cincin cahaya + 3 pecahan segitiga kristal berputar"),
                            Triple("Pulse", "Cincin Pulse Glow", "Lingkaran mengembang & menipis dengan pendaran lembut"),
                            Triple("Off", "None (Mati)", "Matikan efek visual saat menyentuh layar")
                        ).forEachIndexed { i, (id, lbl, desc) ->
                            FullBlockSelectCard(i, route, if (id == "Off") R.drawable.ic_cerolynn_none else R.drawable.ic_cerolynn_animasi, lbl, desc, appSettings.touchAnimTemplate == id) {
                                appSettings = appSettings.copy(touchAnimTemplate = id); CerolynnPrefsRepository.saveAppSettings(context, appSettings)
                            }
                        }
                        if (appSettings.touchAnimTemplate != "Off") {
                            Text("Sumber Warna Kristal", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.cerolynnStaggeredEntrance(3, route))
                            FullBlockSelectCard(4, route, R.drawable.ic_cerolynn_ui, "Default (Biru Kristal & Ungu)", "Palet kristal biru langit & ungu bercahaya", appSettings.touchAnimColorMode != "Global") {
                                appSettings = appSettings.copy(touchAnimColorMode = "Default"); CerolynnPrefsRepository.saveAppSettings(context, appSettings)
                            }
                            FullBlockSelectCard(5, route, R.drawable.ic_cerolynn_theme, "Ikuti Global Style", "Gradasi kristal mengikuti warna tema aktif", appSettings.touchAnimColorMode == "Global") {
                                appSettings = appSettings.copy(touchAnimColorMode = "Global"); CerolynnPrefsRepository.saveAppSettings(context, appSettings)
                            }
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth().cerolynnStaggeredEntrance(6, route)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { appSettings = appSettings.copy(touchAnimInvertColors = !appSettings.touchAnimInvertColors); CerolynnPrefsRepository.saveAppSettings(context, appSettings) }) {
                                        Text("Balik Susunan Warna (Primary ↔ Secondary)", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                                        Switch(checked = appSettings.touchAnimInvertColors, onCheckedChange = { appSettings = appSettings.copy(touchAnimInvertColors = it); CerolynnPrefsRepository.saveAppSettings(context, appSettings) })
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().clickable { appSettings = appSettings.copy(touchAnimHaptic = !appSettings.touchAnimHaptic); CerolynnPrefsRepository.saveAppSettings(context, appSettings) }) {
                                        Text("Getaran Mikro (Micro-Haptic)", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                                        Switch(checked = appSettings.touchAnimHaptic, onCheckedChange = { appSettings = appSettings.copy(touchAnimHaptic = it); CerolynnPrefsRepository.saveAppSettings(context, appSettings) })
                                    }
                                    Text("Ukuran Efek (${(appSettings.touchAnimSize * 100).toInt()}%)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    Slider(value = appSettings.touchAnimSize, valueRange = 0.6f..1.6f, onValueChange = { appSettings = appSettings.copy(touchAnimSize = it); CerolynnPrefsRepository.saveAppSettings(context, appSettings) })
                                    Text("Kecepatan Animasi (${(appSettings.touchAnimSpeed * 100).toInt()}%)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    Slider(value = appSettings.touchAnimSpeed, valueRange = 0.6f..1.6f, onValueChange = { appSettings = appSettings.copy(touchAnimSpeed = it); CerolynnPrefsRepository.saveAppSettings(context, appSettings) })
                                    Text("Intensitas Glow (${(appSettings.touchAnimGlow * 100).toInt()}%)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                    Slider(value = appSettings.touchAnimGlow, valueRange = 0f..1f, onValueChange = { appSettings = appSettings.copy(touchAnimGlow = it); CerolynnPrefsRepository.saveAppSettings(context, appSettings) })
                                }
                            }
                        }
                    }
                    "homescreen" -> {
                        val focusManager = LocalFocusManager.current
                        var titleDraft by remember(headerConfig.title) { mutableStateOf(headerConfig.title) }
                        var subDraft by remember(headerConfig.subtitle) { mutableStateOf(headerConfig.subtitle) }
                        var pendingLogoUri by remember { mutableStateOf<Uri?>(null) }
                        var pendingBannerImgUri by remember { mutableStateOf<Uri?>(null) }
                        var pendingBannerVidUri by remember { mutableStateOf<Uri?>(null) }
                        var showBannerActionDialog by remember { mutableStateOf(false) }
                        val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { if (it != null) pendingLogoUri = it }
                        val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
                            if (uri != null) { if (context.contentResolver.getType(uri).orEmpty().startsWith("video/")) pendingBannerVidUri = uri else pendingBannerImgUri = uri }
                        }
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth().cerolynnStaggeredEntrance(0, route)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Nama Utama (Kiri Atas)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                                    NoneResetIconButton { titleDraft = "Cerolynn AI"; headerConfig = headerConfig.copy(title = titleDraft); CerolynnPrefsRepository.saveHomeHeaderConfig(context, headerConfig) }
                                }
                                OutlinedTextField(value = titleDraft, onValueChange = { titleDraft = it; headerConfig = headerConfig.copy(title = it.ifBlank { "Cerolynn AI" }); CerolynnPrefsRepository.saveHomeHeaderConfig(context, headerConfig) }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }), modifier = Modifier.fillMaxWidth())
                            }
                        }
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth().cerolynnStaggeredEntrance(1, route)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Penjelasan Singkat", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                                    NoneResetIconButton { subDraft = "Hello My creator, feels free to use my facility without limit"; headerConfig = headerConfig.copy(subtitle = subDraft); CerolynnPrefsRepository.saveHomeHeaderConfig(context, headerConfig) }
                                }
                                OutlinedTextField(value = subDraft, onValueChange = { subDraft = it; headerConfig = headerConfig.copy(subtitle = it); CerolynnPrefsRepository.saveHomeHeaderConfig(context, headerConfig) }, maxLines = 2, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }), modifier = Modifier.fillMaxWidth())
                            }
                        }
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth().cerolynnStaggeredEntrance(2, route)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Logo Kiri Atas (Rasio 1:1)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))) {
                                        if (!headerConfig.customLogoPath.isNullOrBlank() && File(headerConfig.customLogoPath!!).exists()) AsyncImage(model = File(headerConfig.customLogoPath!!), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        else Image(painter = painterResource(id = R.drawable.ic_cerolynn_app_default), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    }
                                    OutlinedButton(onClick = { logoPicker.launch("image/*") }, modifier = Modifier.weight(1f)) { Text("Pilih Foto Logo") }
                                    NoneResetIconButton { headerConfig = headerConfig.copy(customLogoPath = null); CerolynnPrefsRepository.saveHomeHeaderConfig(context, headerConfig) }
                                }
                            }
                        }
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth().cerolynnStaggeredEntrance(3, route)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Jumlah Kolom Grid Fitur", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf(2, 3, 4, 5).forEach { col ->
                                        val active = headerConfig.gridColumns == col
                                        Surface(shape = RoundedCornerShape(12.dp), color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline), modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).cerolynnInteractiveSink(0.93f, 40L) { headerConfig = headerConfig.copy(gridColumns = col); CerolynnPrefsRepository.saveHomeHeaderConfig(context, headerConfig) }) {
                                            Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) { Text("${col}x", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface) }
                                        }
                                    }
                                }
                            }
                        }
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth().cerolynnStaggeredEntrance(4, route)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Banner Bawah Kartu (Rasio 16:9)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    val bannerFile = headerConfig.bannerUri?.let { File(it) }?.takeIf { it.exists() }
                                    val vidThumb by produceState<android.graphics.Bitmap?>(initialValue = null, bannerFile?.absolutePath, bannerFile?.lastModified()) {
                                        value = if (bannerFile != null && headerConfig.bannerIsVideo) {
                                            withContext(Dispatchers.IO) {
                                                runCatching { val r = MediaMetadataRetriever(); try { r.setDataSource(bannerFile.absolutePath); r.getFrameAtTime(0) } finally { r.release() } }.getOrNull()
                                            }
                                        } else null
                                    }
                                    Box(modifier = Modifier.width(72.dp).height(42.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant).border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                                        val thumbBmp = vidThumb
                                        when {
                                            thumbBmp != null -> Image(bitmap = thumbBmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                            bannerFile != null -> AsyncImage(model = bannerFile, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                            else -> Image(painter = painterResource(id = R.drawable.ic_cerolynn_none), contentDescription = null, colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurfaceVariant), modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    OutlinedButton(onClick = { bannerPicker.launch("*/*") }, modifier = Modifier.weight(1f)) { Text("Pilih Foto / Video") }
                                    NoneResetIconButton { headerConfig.bannerUri?.let { runCatching { File(it).delete() } }; headerConfig = headerConfig.copy(bannerUri = null, bannerIsVideo = false); CerolynnPrefsRepository.saveHomeHeaderConfig(context, headerConfig) }
                                }
                                val allFeatures = remember { CerolynnPrefsRepository.loadFeatures(context) }
                                val actionLabel = remember(headerConfig.bannerClickAction, allFeatures) {
                                    when (val a = headerConfig.bannerClickAction) {
                                        "none" -> "None (Tidak Ada Aksi)"
                                        "settings:root" -> "Pengaturan: Menu Utama"
                                        "settings:ui_interface" -> "Pengaturan: UI Interface"
                                        "settings:theme" -> "Pengaturan: Theme"
                                        "settings:style" -> "Pengaturan: Global Style"
                                        "settings:sound" -> "Pengaturan: Touch Sound"
                                        "settings:homescreen" -> "Pengaturan: Homescreen"
                                        "settings:transisi" -> "Pengaturan: Transisi"
                                        "settings:system_info" -> "Pengaturan: System Info"
                                        else -> if (a.startsWith("feature:")) "Fitur: " + (allFeatures.find { it.id == a.removePrefix("feature:") }?.title ?: "AI") else "Pengaturan: System Info"
                                    }
                                }
                                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)), modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).cerolynnInteractiveSink(0.96f, 40L) { showBannerActionDialog = true }) {
                                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Aksi Saat Banner Diketuk", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                            Text(actionLabel, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = MaterialTheme.colorScheme.primary)
                                        }
                                        Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                        if (showBannerActionDialog) {
                            val allFeatures = remember { CerolynnPrefsRepository.loadFeatures(context) }
                            val options = buildList {
                                add("none" to "None (Tidak Ada Aksi)")
                                add("settings:system_info" to "Pengaturan: System Info")
                                add("settings:root" to "Pengaturan: Menu Utama")
                                add("settings:ui_interface" to "Pengaturan: UI Interface")
                                add("settings:theme" to "Pengaturan: Theme")
                                add("settings:style" to "Pengaturan: Global Style")
                                add("settings:sound" to "Pengaturan: Touch Sound")
                                add("settings:homescreen" to "Pengaturan: Homescreen")
                                add("settings:transisi" to "Pengaturan: Transisi")
                                allFeatures.forEach { f -> add("feature:${f.id}" to "Fitur: ${f.title}") }
                            }
                            MonoAlertDialog(onDismissRequest = { showBannerActionDialog = false }, title = { Text("Tujuan Klik Banner") }, content = { pPad, _ ->
                                Column(modifier = Modifier.padding(pPad).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    options.forEach { (actId, lbl) ->
                                        val active = headerConfig.bannerClickAction == actId
                                        Surface(shape = RoundedCornerShape(12.dp), color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)), modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).cerolynnInteractiveSink(0.96f, 35L) {
                                            headerConfig = headerConfig.copy(bannerClickAction = actId)
                                            CerolynnPrefsRepository.saveHomeHeaderConfig(context, headerConfig)
                                            showBannerActionDialog = false
                                        }) {
                                            Text(lbl, style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Normal), color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
                                        }
                                    }
                                }
                            }, buttons = { MonoCancelDialogButton { showBannerActionDialog = false } })
                        }
                        pendingLogoUri?.let { uri -> SquareImageCropperDialog(sourceUri = uri, onDismiss = { pendingLogoUri = null }) { headerConfig = headerConfig.copy(customLogoPath = it); CerolynnPrefsRepository.saveHomeHeaderConfig(context, headerConfig); pendingLogoUri = null } }
                        pendingBannerImgUri?.let { uri -> Banner16x9ImageCropperDialog(sourceUri = uri, onDismiss = { pendingBannerImgUri = null }) { headerConfig = headerConfig.copy(bannerUri = it, bannerIsVideo = false); CerolynnPrefsRepository.saveHomeHeaderConfig(context, headerConfig); pendingBannerImgUri = null } }
                        pendingBannerVidUri?.let { uri -> Banner16x9VideoPreviewDialog(sourceUri = uri, onDismiss = { pendingBannerVidUri = null }) { headerConfig = headerConfig.copy(bannerUri = it, bannerIsVideo = true); CerolynnPrefsRepository.saveHomeHeaderConfig(context, headerConfig); pendingBannerVidUri = null } }
                    }
                    "icon" -> {
                        var pendingIconUri by remember { mutableStateOf<Uri?>(null) }
                        val iconPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { if (it != null) pendingIconUri = it }
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth().cerolynnStaggeredEntrance(0, route)) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))) {
                                    val cp = appSettings.customLauncherIconPath
                                    if (!cp.isNullOrBlank() && File(cp).exists()) AsyncImage(model = File(cp), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    else Image(painter = painterResource(id = R.drawable.ic_cerolynn_app_default), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                }
                                OutlinedButton(onClick = { iconPicker.launch("image/*") }, modifier = Modifier.weight(1f)) { Text("Ganti Icon Aplikasi") }
                                NoneResetIconButton { appSettings = appSettings.copy(launcherIconMode = "Default", customLauncherIconPath = null); CerolynnPrefsRepository.saveAppSettings(context, appSettings) }
                            }
                        }
                        pendingIconUri?.let { uri -> SquareImageCropperDialog(sourceUri = uri, onDismiss = { pendingIconUri = null }) { appSettings = appSettings.copy(launcherIconMode = "Custom", customLauncherIconPath = it); CerolynnPrefsRepository.saveAppSettings(context, appSettings); pendingIconUri = null } }
                    }
                    "transisi" -> {
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth().cerolynnStaggeredEntrance(0, route)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Kekuatan Blur Perpindahan (${(appSettings.blurStrength * 100).toInt()}%)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Slider(value = appSettings.blurStrength, onValueChange = { appSettings = appSettings.copy(blurStrength = it); CerolynnPrefsRepository.saveAppSettings(context, appSettings) })
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Mati (0% • Anti Lag)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Full (100%)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).cerolynnStaggeredEntrance(1, route).cerolynnInteractiveSink(0.97f, 40L) { appSettings = appSettings.copy(entranceAnimEnabled = !appSettings.entranceAnimEnabled); CerolynnPrefsRepository.saveAppSettings(context, appSettings) }) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Animasi Masuk Fade & Bounce", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("Ketuk di mana saja pada kotak ini untuk menyalakan/mematikan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = appSettings.entranceAnimEnabled, onCheckedChange = { appSettings = appSettings.copy(entranceAnimEnabled = it); CerolynnPrefsRepository.saveAppSettings(context, appSettings) })
                            }
                        }
                    }
                    "system_info" -> SystemInfoSection(context, route)
                }
            }
        }
    }
    if (showFolderDialog) {
        var folderDraft by remember { mutableStateOf(currentFolder) }
        MonoAlertDialog(onDismissRequest = { showFolderDialog = false }, title = { Text("Folder Hasil Output") }, content = { p, _ -> Column(modifier = Modifier.padding(p)) { OutlinedTextField(value = folderDraft, onValueChange = { folderDraft = it }, singleLine = true, modifier = Modifier.fillMaxWidth()) } }, buttons = {
            MonoCancelDialogButton { showFolderDialog = false }; Spacer(modifier = Modifier.width(8.dp))
            Button(onClick = { CerolynnPrefsRepository.setOutputFolderName(context, folderDraft); currentFolder = CerolynnPrefsRepository.getOutputFolderName(context); showFolderDialog = false }) { Text("Simpan") }
        })
    }
    if (showHelpDialog) MonoAlertDialog(onDismissRequest = { showHelpDialog = false }, title = { Text("Bantuan & Panduan") }, content = { p, _ -> Column(modifier = Modifier.padding(p)) { Text("• Mode Hemat RAM aktif otomatis pada HP RAM 4 GB.\n• Setel Blur ke 0% di menu Transisi jika terasa berat.\n• Video banner mendukung MP4/MKV/WebM maksimal 500 MB.", style = MaterialTheme.typography.bodySmall) } }, buttons = { Button(onClick = { showHelpDialog = false }) { Text("Mengerti") } })
    if (showVersionDialog) MonoAlertDialog(onDismissRequest = { showVersionDialog = false }, title = { Text("Cerolynn AI") }, content = { p, _ -> Column(modifier = Modifier.padding(p)) { Text("Versi ${BuildConfig.VERSION_NAME} • Offline-First AI Workstation", style = MaterialTheme.typography.bodyMedium) } }, buttons = { Button(onClick = { showVersionDialog = false }) { Text("Tutup") } })
    if (showLicenseDialog) MonoAlertDialog(onDismissRequest = { showLicenseDialog = false }, title = { Text("Lisensi Open Source") }, content = { p, _ -> Column(modifier = Modifier.padding(p)) { Text("Ditenagai MNN Inference Engine, Real-ESRGAN, dan Jetpack Compose.", style = MaterialTheme.typography.bodySmall) } }, buttons = { Button(onClick = { showLicenseDialog = false }) { Text("Tutup") } })
    if (showResetAllDialog) MonoAlertDialog(onDismissRequest = { showResetAllDialog = false }, title = { Text("Reset Semua Pengaturan?") }, content = { p, _ -> Column(modifier = Modifier.padding(p)) { Text("Semua tema, warna, suara sentuh, banner, dan nama akan dikembalikan ke default.", style = MaterialTheme.typography.bodySmall) } }, buttons = {
        MonoCancelDialogButton { showResetAllDialog = false }; Spacer(modifier = Modifier.width(8.dp))
        Button(onClick = { appSettings = CerolynnAppSettings(); CerolynnPrefsRepository.saveAppSettings(context, appSettings); headerConfig = HomeHeaderConfig(); CerolynnPrefsRepository.saveHomeHeaderConfig(context, headerConfig); showResetAllDialog = false }) { Text("Reset") }
    })
}
@Composable
private fun SettingsNavCard(index: Int, routeKey: String, iconRes: Int, title: String, subtitle: String, onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).cerolynnStaggeredEntrance(index, routeKey).cerolynnInteractiveSink(0.96f, 55L, onClick)) {
        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(painter = painterResource(id = iconRes), contentDescription = null, colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface), modifier = Modifier.size(24.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun FullBlockSelectCard(index: Int, routeKey: String, iconRes: Int, title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Surface(shape = RoundedCornerShape(16.dp), color = bg, border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).cerolynnStaggeredEntrance(index, routeKey).cerolynnInteractiveSink(0.96f, 45L, onClick)) {
        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(painter = painterResource(id = iconRes), contentDescription = null, colorFilter = ColorFilter.tint(fg), modifier = Modifier.size(24.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = fg)
                Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = fg.copy(alpha = 0.8f))
            }
        }
    }
}
@Composable
private fun NoneResetIconButton(onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).cerolynnInteractiveSink(0.90f, 40L, onClick)) {
        Box(contentAlignment = Alignment.Center) { Image(painter = painterResource(id = R.drawable.ic_cerolynn_none), contentDescription = "Reset", colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface), modifier = Modifier.size(20.dp)) }
    }
}

@Composable
private fun SystemInfoSection(context: Context, routeKey: String) {
    val sysStats = remember(routeKey) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val tr = mi.totalMem / 1073741824.0
        val ar = mi.availMem / 1073741824.0
        val stat = StatFs(Environment.getDataDirectory().path)
        val tg = (stat.blockCountLong * stat.blockSizeLong) / 1073741824.0
        val fg = (stat.availableBlocksLong * stat.blockSizeLong) / 1073741824.0
        doubleArrayOf(tr, ar, (tr - ar).coerceAtLeast(0.0), tg, fg, (tg - fg).coerceAtLeast(0.0))
    }
    val totRam = sysStats[0]; val availRam = sysStats[1]; val usedRam = sysStats[2]
    val totGb = sysStats[3]; val freeGb = sysStats[4]; val usedGb = sysStats[5]

    val batIntent = remember { context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }
    val batLevel = batIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val batScale = batIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
    val batPct = if (batLevel >= 0) (batLevel * 100) / batScale else 0
    val batStatus = when (batIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
        BatteryManager.BATTERY_STATUS_CHARGING -> "Mengisi Daya"
        BatteryManager.BATTERY_STATUS_FULL -> "Penuh"
        else -> "Baterai Aktif"
    }
    val batTemp = (batIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
    val batVolt = (batIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0) / 1000f

    val socName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && Build.SOC_MODEL.isNotBlank() && Build.SOC_MODEL != "unknown") Build.SOC_MODEL else Build.HARDWARE.uppercase()
    val cores = Runtime.getRuntime().availableProcessors()
    val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
    val dm = context.resources.displayMetrics
    val rt = Runtime.getRuntime()
    val jvmUsed = (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)
    val jvmMax = rt.maxMemory() / (1024L * 1024L)

    val vitalItems = listOf(
        Triple(R.drawable.ic_cerolynn_hardware, "Prosesor & CPU", "$socName • $cores Core ($abi)"),
        Triple(R.drawable.ic_cerolynn_ui, "Memori RAM", String.format(Locale.US, "Terpakai %.1f / %.1f GB (Sisa %.1f GB)", usedRam, totRam, availRam)),
        Triple(R.drawable.ic_cerolynn_storage, "Penyimpanan Internal", String.format(Locale.US, "Terpakai %.1f / %.1f GB (Sisa %.1f GB)", usedGb, totGb, freeGb)),
        Triple(R.drawable.ic_cerolynn_transisi, "Baterai & Daya", String.format(Locale.US, "%d%% • %s (%.1f°C • %.2fV)", batPct, batStatus, batTemp, batVolt))
    )
    vitalItems.forEachIndexed { idx, (iconRes, title, detail) ->
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primary, border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary), modifier = Modifier.fillMaxWidth().cerolynnStaggeredEntrance(idx, routeKey)) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Image(painter = painterResource(id = iconRes), contentDescription = null, colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onPrimary), modifier = Modifier.size(24.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onPrimary)
                    Text(detail, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f))
                }
            }
        }
    }

    val secSpecs = listOf(
        "Model Perangkat" to "${Build.MANUFACTURER.uppercase()} ${Build.MODEL} (${Build.DEVICE})",
        "Sistem Operasi" to "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})",
        "Patch Keamanan" to "${Build.VERSION.SECURITY_PATCH} • ${Build.ID}",
        "Resolusi Layar" to "${dm.widthPixels} × ${dm.heightPixels} px (${dm.densityDpi} DPI)",
        "Mesin AI Offline" to "MNN Inference Engine • FP16 / OpenCL",
        "Heap Memori Aplikasi" to "$jvmUsed / $jvmMax MB"
    )
    secSpecs.forEachIndexed { idx, (k, v) ->
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)), modifier = Modifier.fillMaxWidth().cerolynnStaggeredEntrance(idx + vitalItems.size, routeKey)) {
            Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(k, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(v, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AudioOneSecTrimmerDialog(sourceUri: Uri, onDismiss: () -> Unit, onSavedWav: (String) -> Unit) {
    val context = LocalContext.current
    val totalMs = remember(sourceUri) { CerolynnSoundManager.getAudioDurationMs(context, sourceUri) }
    val clipLenMs = remember(totalMs) { totalMs.coerceIn(150L, 1000L) }
    val maxStart = (totalMs - clipLenMs).coerceAtLeast(0L)
    var startMs by remember { mutableStateOf(0f) }
    var busy by remember { mutableStateOf(false) }
    MonoAlertDialog(onDismissRequest = onDismiss, title = { Text("Potong Audio (Maks. 1 Detik)") }, content = { p, _ ->
        Column(modifier = Modifier.padding(p), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(String.format(Locale.US, "Mulai: %.2f dtk → Selesai: %.2f dtk", startMs / 1000f, (startMs + clipLenMs) / 1000f), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
            if (maxStart > 0L) Slider(value = startMs, onValueChange = { startMs = it }, valueRange = 0f..maxStart.toFloat())
            OutlinedButton(enabled = !busy, onClick = { busy = true; CerolynnSoundManager.trimAudioToWav1Sec(context, sourceUri, startMs.toLong(), clipLenMs)?.let { CerolynnSoundManager.playCustomFile(it) }; busy = false }, modifier = Modifier.fillMaxWidth()) { Text("Tes Putar Bagian Ini") }
        }
    }, buttons = {
        MonoCancelDialogButton(onClick = onDismiss); Spacer(modifier = Modifier.width(8.dp))
        Button(enabled = !busy, onClick = { busy = true; val out = CerolynnSoundManager.trimAudioToWav1Sec(context, sourceUri, startMs.toLong(), clipLenMs); busy = false; if (out != null) onSavedWav(out) }) { Text("OK") }
    })
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Banner16x9ImageCropperDialog(sourceUri: Uri, onDismiss: () -> Unit, onSaved: (String) -> Unit) {
    val context = LocalContext.current
    var zoom by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    MonoAlertDialog(onDismissRequest = onDismiss, title = { Text("Crop Banner 16:9") }, content = { p, _ ->
        Column(modifier = Modifier.padding(p), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Cubit zoom & geser foto dalam bingkai 16:9:", style = MaterialTheme.typography.bodySmall)
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(14.dp)).background(Color.Black).border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp)).pointerInput(Unit) {
                detectTransformGestures { _, pan, z, _ -> zoom = (zoom * z).coerceIn(1f, 3f); offset = Offset((offset.x + pan.x).coerceIn(-240f, 240f), (offset.y + pan.y).coerceIn(-160f, 160f)) }
            }) { AsyncImage(model = sourceUri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = zoom; scaleY = zoom; translationX = offset.x; translationY = offset.y }) }
        }
    }, buttons = {
        MonoCancelDialogButton(onClick = onDismiss); Spacer(modifier = Modifier.width(8.dp))
        Button(onClick = { CerolynnPrefsRepository.saveBannerImage16x9(context, sourceUri, (0.5f - offset.x / 600f).coerceIn(0.1f, 0.9f), (0.5f - offset.y / 400f).coerceIn(0.1f, 0.9f), zoom)?.let(onSaved) }) { Text("Terapkan") }
    })
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Banner16x9VideoPreviewDialog(sourceUri: Uri, onDismiss: () -> Unit, onSaved: (String) -> Unit) {
    val context = LocalContext.current
    var copying by remember { mutableStateOf(false) }
    MonoAlertDialog(onDismissRequest = onDismiss, title = { Text("Pratinjau Video Banner 16:9") }, content = { p, _ ->
        Box(modifier = Modifier.padding(p).fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(14.dp)).background(Color.Black).border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))) {
            AndroidView(modifier = Modifier.fillMaxSize(), factory = { ctx ->
                TextureView(ctx).apply {
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        var mp: MediaPlayer? = null
                        override fun onSurfaceTextureAvailable(st: android.graphics.SurfaceTexture, w: Int, h: Int) { runCatching { mp = MediaPlayer().apply { setDataSource(ctx, sourceUri); setSurface(Surface(st)); isLooping = true; setVolume(0f, 0f); setOnPreparedListener { start() }; prepareAsync() } } }
                        override fun onSurfaceTextureSizeChanged(st: android.graphics.SurfaceTexture, w: Int, h: Int) {}
                        override fun onSurfaceTextureDestroyed(st: android.graphics.SurfaceTexture): Boolean { runCatching { mp?.release() }; return true }
                        override fun onSurfaceTextureUpdated(st: android.graphics.SurfaceTexture) {}
                    }
                }
            })
        }
    }, buttons = {
        MonoCancelDialogButton(onClick = onDismiss); Spacer(modifier = Modifier.width(8.dp))
        Button(enabled = !copying, onClick = {
            copying = true
            File(context.filesDir, "cerolynn_media").listFiles()?.filter { it.name.startsWith("home_banner_") }?.forEach { it.delete() }
            val saved = CerolynnPrefsRepository.copyMediaToInternal(context, sourceUri, "home_banner_${System.currentTimeMillis()}.mp4")
            copying = false; if (saved != null) onSaved(saved)
        }) { Text(if (copying) "Menyalin..." else "Terapkan") }
    })
}
