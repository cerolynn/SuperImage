import androidx.compose.foundation.Image
package com.zhenxiang.superimage.settings

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.essenty.lifecycle.ext.collectAsStateWithLifecycle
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

    // Level navigasi: "root", "ui_interface", "system_info", atau sub-menu UI ("theme", "style", "sound", "anim", "homescreen", "icon", "transisi")
    var screenRoute by remember { mutableStateOf("root") }

    var headerConfig by remember { mutableStateOf(CerolynnPrefsRepository.loadHomeHeaderConfig(context)) }
    var appSettings by remember { mutableStateOf(CerolynnPrefsRepository.loadAppSettings(context)) }
    var currentFolder by remember { mutableStateOf(CerolynnPrefsRepository.getOutputFolderName(context)) }

    var showFolderDialog by remember { mutableStateOf(false) }
    var showVersionDialog by remember { mutableStateOf(false) }
    var showLicenseDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }

    val navigateBack = {
        when (screenRoute) {
            "root" -> CerolynnTransitionController.runTransition(scope) { component.navigation.pop() }
            "ui_interface", "system_info" -> screenRoute = "root"
            else -> screenRoute = "ui_interface"
        }
    }
    BackHandler { navigateBack() }

    val topTitle = when (screenRoute) {
        "root" -> "Pengaturan"
        "ui_interface" -> "UI Interface"
        "system_info" -> "System Info"
        "theme" -> "Theme"
        "style" -> "Global Style"
        "sound" -> "Touch Sound"
        "anim" -> "Touch Animation"
        "homescreen" -> "Homescreen"
        "icon" -> "Icon Aplikasi"
        "transisi" -> "Transisi & Animasi"
        else -> "Pengaturan"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = navigateBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Kembali")
                }
                Text(
                    text = topTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (screenRoute) {
                "root" -> {
                    // BAGIAN ATAS: Menu Bertingkat
                    SettingsMenuTile(
                        iconRes = R.drawable.ic_cerolynn_ui,
                        title = "UI Interface",
                        subtitle = "Theme, Global Style, Touch Sound, Touch Animation, Homescreen, Icon, Transisi",
                        showArrow = true,
                        onClick = { screenRoute = "ui_interface" }
                    )
                    SettingsMenuTile(
                        iconRes = R.drawable.ic_cerolynn_storage,
                        title = "Folder Hasil",
                        subtitle = "Pictures/$currentFolder",
                        showArrow = false,
                        onClick = { showFolderDialog = true }
                    )
                    SettingsMenuTile(
                        iconRes = R.drawable.ic_cerolynn_phone,
                        title = "System Info",
                        subtitle = "Pemantau perangkat, chipset, kernel, RAM real-time & baterai",
                        showArrow = true,
                        onClick = { screenRoute = "system_info" }
                    )

                    Divider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                    )

                    // BAGIAN BAWAH: Menu Langsung
                    SettingsMenuTile(
                        iconRes = R.drawable.ic_cerolynn_info,
                        title = "Version",
                        subtitle = "Cerolynn AI v${BuildConfig.VERSION_NAME}",
                        showArrow = false,
                        onClick = { showVersionDialog = true }
                    )
                    SettingsMenuTile(
                        iconRes = R.drawable.ic_cerolynn_lisence,
                        title = "Lisensi",
                        subtitle = "Informasi lisensi & arsitektur offline",
                        showArrow = false,
                        onClick = { showLicenseDialog = true }
                    )
                    SettingsMenuTile(
                        iconRes = R.drawable.ic_cerolynn_help,
                        title = "Help",
                        subtitle = "Panduan penggunaan & mode hemat RAM 4GB",
                        showArrow = false,
                        onClick = { showHelpDialog = true }
                    )
                }

                "ui_interface" -> {
                    SettingsMenuTile(R.drawable.ic_cerolynn_ui, "Theme", "Mengikuti perangkat, Terang, Gelap", true) { screenRoute = "theme" }
                    SettingsMenuTile(R.drawable.ic_cerolynn_edit, "Global Style", "${appSettings.accentPreset} • ${appSettings.frameStyle}", true) { screenRoute = "style" }
                    SettingsMenuTile(R.drawable.ic_cerolynn_setting, "Touch Sound", "Coming Soon • Efek suara ketukan layar", true) { screenRoute = "sound" }
                    SettingsMenuTile(R.drawable.ic_cerolynn_reload, "Touch Animation", "Coming Soon • Efek sentuh lingkaran HD", true) { screenRoute = "anim" }
                    SettingsMenuTile(R.drawable.ic_cerolynn_home, "Homescreen", "Logo kiri atas, nama, grid ${headerConfig.gridColumns} kolom, banner", true) { screenRoute = "homescreen" }
                    SettingsMenuTile(R.drawable.ic_cerolynn_edit, "Icon", "Logo aplikasi utama (Crop 1:1, maks 20 MB)", true) { screenRoute = "icon" }
                    SettingsMenuTile(R.drawable.ic_cerolynn_reload, "Transisi", "Blur ${(appSettings.blurStrength * 100).toInt()}% • Animasi ${if (appSettings.entranceAnimEnabled) "Aktif" else "Mati"}", true) { screenRoute = "transisi" }
                }

                "system_info" -> {
                    SystemInfoDashboardContent()
                }

                else -> {
                    UiInterfaceSubScreen(
                        route = screenRoute,
                        viewModel = viewModel,
                        headerConfig = headerConfig,
                        onHeaderConfigChange = {
                            headerConfig = it
                            CerolynnPrefsRepository.saveHomeHeaderConfig(context, it)
                        },
                        appSettings = appSettings,
                        onAppSettingsChange = {
                            appSettings = it
                            CerolynnPrefsRepository.saveAppSettings(context, it)
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showFolderDialog) {
        var folderInput by remember { mutableStateOf(currentFolder) }
        MonoAlertDialog(
            onDismissRequest = { showFolderDialog = false },
            title = { Text("Folder Tujuan Hasil Media") },
            content = { dPadding, _ ->
                Column(modifier = Modifier.padding(dPadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Masukkan nama folder di dalam Pictures/. Jika folder sudah ada, hasil otomatis masuk ke folder tersebut tanpa membuat duplikat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = folderInput,
                        onValueChange = { folderInput = it },
                        singleLine = true,
                        label = { Text("Nama Folder") },
                        modifier = Modifier.fillMaxWidth()
                    )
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

    if (showVersionDialog) {
        MonoAlertDialog(
            onDismissRequest = { showVersionDialog = false },
            title = { Text("Version") },
            content = { dPadding, _ ->
                Column(modifier = Modifier.padding(dPadding), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Cerolynn AI Studio", fontWeight = FontWeight.Bold)
                    Text("Versi Aplikasi: ${BuildConfig.VERSION_NAME}")
                    Text("Mode Eksekusi: 100% Offline Local Engine")
                }
            },
            buttons = { MonoCloseDialogButton { showVersionDialog = false } }
        )
    }

    if (showLicenseDialog) {
        MonoAlertDialog(
            onDismissRequest = { showLicenseDialog = false },
            title = { Text("Lisensi") },
            content = { dPadding, _ ->
                Text(
                    "Cerolynn AI menggunakan pustaka open-source Real-ESRGAN / MNN & komponen Android Jetpack di bawah lisensi GPLv3 / Apache 2.0. Seluruh pemrosesan gambar berjalan secara privat dan offline di perangkat pengguna.",
                    modifier = Modifier.padding(dPadding),
                    style = MaterialTheme.typography.bodySmall
                )
            },
            buttons = { MonoCloseDialogButton { showLicenseDialog = false } }
        )
    }

    if (showHelpDialog) {
        MonoAlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text("Help & Panduan") },
            content = { dPadding, _ ->
                Column(modifier = Modifier.padding(dPadding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Pilih kartu fitur di beranda sesuai kebutuhan (Anime, Realistic & Portrait, Vektor, atau Background Remover).", style = MaterialTheme.typography.bodySmall)
                    Text("2. Gunakan tombol Pilihan di ruang kerja untuk mengganti Otak AI dan mengatur Kecepatan Proses.", style = MaterialTheme.typography.bodySmall)
                    Text("3. Untuk HP RAM 4 GB, gunakan mode kecepatan Rendah agar pemrosesan tetap stabil dan tidak kehabisan memori.", style = MaterialTheme.typography.bodySmall)
                }
            },
            buttons = { MonoCloseDialogButton { showHelpDialog = false } }
        )
    }
}

@Composable
fun SettingsMenuTile(
    iconRes: Int,
    title: String,
    subtitle: String,
    showArrow: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .cerolynnInteractiveSink(sinkScale = 0.96f, delayBeforeActionMs = 50L, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (showArrow) {
                Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
@Composable
fun SystemInfoDashboardContent() {
    val context = LocalContext.current
    var tick by remember { mutableStateOf(0) }
    var ramInfoText by remember { mutableStateOf("Memuat...") }
    var storageInfoText by remember { mutableStateOf("Memuat...") }
    var appSizeText by remember { mutableStateOf("Memuat...") }
    var batteryText by remember { mutableStateOf("Memuat...") }

    LaunchedEffect(tick) {
        while (true) {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            val totalRam = mi.totalMem / (1024.0 * 1024.0 * 1024.0)
            val usedRam = (mi.totalMem - mi.availMem) / (1024.0 * 1024.0 * 1024.0)
            val freeRam = mi.availMem / (1024.0 * 1024.0 * 1024.0)
            ramInfoText = String.format(Locale.US, "Terpakai %.2f GB / %.2f GB (Sisa %.2f GB)", usedRam, totalRam, freeRam)

            val stat = StatFs(Environment.getDataDirectory().path)
            val totalSt = (stat.blockCountLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
            val freeSt = (stat.availableBlocksLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
            storageInfoText = String.format(Locale.US, "Terpakai %.1f GB / %.1f GB", totalSt - freeSt, totalSt)

            val appBytes = runCatching {
                val apkFile = File(context.applicationInfo.sourceDir)
                val cacheSize = context.cacheDir.walkTopDown().filter { it.isFile }.map { it.length() }.sum()
                val filesSize = context.filesDir.walkTopDown().filter { it.isFile }.map { it.length() }.sum()
                apkFile.length() + cacheSize + filesSize
            }.getOrDefault(0L)
            appSizeText = String.format(Locale.US, "%.1f MB dari %.1f GB total", appBytes / (1024.0 * 1024.0), totalSt)

            val batIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = batIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val temp = (batIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
            val healthCode = batIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_GOOD)
            val healthLabel = when (healthCode) {
                BatteryManager.BATTERY_HEALTH_GOOD -> "Baik"
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Panas"
                else -> "Normal"
            }
            batteryText = "$level% • Suhu ${temp}°C • Kesehatan: $healthLabel"

            delay(1000L)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Pemantau Real-Time (Auto 1 detik)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        IconButton(onClick = { tick++ }) {
            Icon(painterResource(id = R.drawable.ic_cerolynn_reload), contentDescription = "Refresh Info", modifier = Modifier.size(19.dp))
        }
    }

    // 1 Ikon Phone untuk seluruh info perangkat & OS
    SystemInfoGroupedCard(
        iconRes = R.drawable.ic_cerolynn_phone,
        groupTitle = "Perangkat & Sistem Operasi",
        rows = listOf(
            "Merek & Model" to "${Build.MANUFACTURER.uppercase()} ${Build.MODEL}",
            "Versi Android" to "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            "Arsitektur" to (Build.SUPPORTED_ABIS.firstOrNull() ?: "ARM64"),
            "Build ID" to Build.DISPLAY
        )
    )

    // 1 Ikon Hardware untuk Chipset, Core, & Kernel
    val socName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL else Build.HARDWARE
    val coreCount = Runtime.getRuntime().availableProcessors()
    val kernelVer = System.getProperty("os.version") ?: "-"
    SystemInfoGroupedCard(
        iconRes = R.drawable.ic_cerolynn_hardware,
        groupTitle = "Hardware, Chipset & Kernel",
        rows = listOf(
            "Chipset / SoC" to socName,
            "Konfigurasi Core" to "$coreCount-Core (${Build.BOARD})",
            "Versi Kernel" to kernelVer
        )
    )

    // 1 Ikon Storage untuk RAM real-time, Penyimpanan, & Baterai
    SystemInfoGroupedCard(
        iconRes = R.drawable.ic_cerolynn_storage,
        groupTitle = "Memori, Penyimpanan & Baterai",
        rows = listOf(
            "RAM Real-Time" to ramInfoText,
            "Penyimpanan HP" to storageInfoText,
            "Ruang Cerolynn AI" to appSizeText,
            "Status Baterai" to batteryText
        )
    )
}

@Composable
private fun SystemInfoGroupedCard(
    iconRes: Int,
    groupTitle: String,
    rows: List<Pair<String, String>>
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(painterResource(id = iconRes), contentDescription = groupTitle, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(groupTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                rows.forEach { (k, v) ->
                    Column {
                        Text(k, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(v, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UiInterfaceSubScreen(
    route: String,
    viewModel: SettingsPageComponent.ViewModel,
    headerConfig: HomeHeaderConfig,
    onHeaderConfigChange: (HomeHeaderConfig) -> Unit,
    appSettings: CerolynnAppSettings,
    onAppSettingsChange: (CerolynnAppSettings) -> Unit
) {
    val context = LocalContext.current
    var pendingCropTarget by remember { mutableStateOf<Pair<String, Uri>?>(null) }

    val homeLogoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) pendingCropTarget = "home_logo" to uri
    }
    val appIconPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) pendingCropTarget = "app_icon" to uri
    }
    val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val saved = CerolynnPrefsRepository.copyMediaToInternal(context, uri, "home_banner_${System.currentTimeMillis()}.png")
            if (saved != null) onHeaderConfigChange(headerConfig.copy(bannerUri = saved, bannerIsVideo = false))
        }
    }
    val soundPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val saved = CerolynnPrefsRepository.copyMediaToInternal(context, uri, "touch_sound_${System.currentTimeMillis()}")
            if (saved != null) onAppSettingsChange(appSettings.copy(touchSoundMode = "Custom", touchSoundUri = saved))
        }
    }
    val animPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val saved = CerolynnPrefsRepository.copyMediaToInternal(context, uri, "touch_anim_${System.currentTimeMillis()}")
            if (saved != null) onAppSettingsChange(appSettings.copy(touchAnimTemplate = "Custom", touchAnimUri = saved))
        }
    }

    when (route) {
        "theme" -> {
            val uiScope = rememberCoroutineScope()
            val currentThemeId by viewModel.themeMode.state
            listOf(
                DayNightMode.AUTO to "Mengikuti Perangkat",
                DayNightMode.DAY to "Mode Terang",
                DayNightMode.NIGHT to "Mode Gelap"
            ).forEach { (mode, label) ->
                val selected = currentThemeId == mode.id
                SettingsMenuTile(R.drawable.ic_cerolynn_ui, label, if (selected) "Aktif sekarang" else "Ketuk untuk menerapkan", false) {
                    uiScope.launch { viewModel.themeMode.setValue(mode.id) }
                }
            }
        }

        "style" -> {
            Text("Tema Warna Global", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            listOf("Default Cyan", "Biru Cerah", "Neon Violet", "Emerald").forEach { preset ->
                val active = appSettings.accentPreset == preset
                SettingsMenuTile(R.drawable.ic_cerolynn_edit, preset, if (active) "Dipilih" else "Ketuk untuk memilih", false) {
                    onAppSettingsChange(appSettings.copy(accentPreset = preset))
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text("Tipe Bingkai Kartu", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            listOf(
                "Cyber Border" to "Garis border neon di pinggir kartu (Default)",
                "Polos" to "Tanpa border luar, mengandalkan depth & bayangan halus"
            ).forEach { (styleName, desc) ->
                val active = appSettings.frameStyle == styleName
                SettingsMenuTile(R.drawable.ic_cerolynn_ui, styleName, if (active) "Aktif • $desc" else desc, false) {
                    onAppSettingsChange(appSettings.copy(frameStyle = styleName))
                }
            }
        }

        "sound" -> {
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)) {
                Text("Coming Soon — Efek suara saat layar diketuk (maks. 1 detik, 10 MB).", modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
            }
            listOf("Off", "Tik Sistem HP", "Custom Audio").forEach { mode ->
                val active = appSettings.touchSoundMode == mode
                SettingsMenuTile(R.drawable.ic_cerolynn_setting, mode, if (active) "Dipilih" else "Ketuk untuk memilih", false) {
                    if (mode == "Custom Audio") soundPicker.launch("audio/*")
                    else onAppSettingsChange(appSettings.copy(touchSoundMode = mode))
                }
            }
        }

        "anim" -> {
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)) {
                Text("Coming Soon — Animasi lingkaran kilau saat layar disentuh (3 template HD atau video custom maks. 1 detik, 10 MB).", modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
            }
            listOf("Off (Kosong)", "Template 1: Cyan Halo", "Template 2: Ripple Pulse", "Template 3: Starburst", "Custom Video").forEach { tpl ->
                val active = appSettings.touchAnimTemplate == tpl
                SettingsMenuTile(R.drawable.ic_cerolynn_reload, tpl, if (active) "Dipilih" else "Ketuk untuk memilih", false) {
                    if (tpl == "Custom Video") animPicker.launch("video/*")
                    else onAppSettingsChange(appSettings.copy(touchAnimTemplate = tpl))
                }
            }
        }

        "homescreen" -> {
            var titleInput by remember { mutableStateOf(headerConfig.title) }
            var subInput by remember { mutableStateOf(headerConfig.subtitle) }

            Text("Nama Utama (Kiri Atas)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = titleInput, onValueChange = { titleInput = it }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Text("Penjelasan Singkat", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = subInput, onValueChange = { subInput = it }, singleLine = true, modifier = Modifier.fillMaxWidth())

            Button(onClick = { onHeaderConfigChange(headerConfig.copy(title = titleInput.ifBlank { "Cerolynn AI" }, subtitle = subInput)) }) {
                Text("Simpan Teks Header")
            }

            Text("Logo Kiri Atas (Rasio 1:1)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier.size(50.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (!headerConfig.customLogoPath.isNullOrBlank() && File(headerConfig.customLogoPath!!).exists()) {
                        AsyncImage(model = File(headerConfig.customLogoPath!!), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Image(painter = painterResource(id = R.drawable.ic_cerolynn_mark), contentDescription = null, modifier = Modifier.size(34.dp))
                    }
                }
                OutlinedButton(onClick = { homeLogoPicker.launch("image/*") }, modifier = Modifier.weight(1f)) {
                    Text("Pilih Foto Logo")
                }
                if (headerConfig.customLogoPath != null) {
                    TextButton(onClick = { onHeaderConfigChange(headerConfig.copy(customLogoPath = null)) }) { Text("Reset") }
                }
            }

            Text("Jumlah Kolom Grid Fitur (${headerConfig.gridColumns} Kolom ke Kanan)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (2..5).forEach { col ->
                    val selected = headerConfig.gridColumns == col
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f).clickable { onHeaderConfigChange(headerConfig.copy(gridColumns = col)) }
                    ) {
                        Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                            Text("${col}×", fontWeight = FontWeight.Bold, color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            Text("Banner Bawah Kartu (Live System Reactor)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { bannerPicker.launch("image/*") }, modifier = Modifier.weight(1f)) {
                    Text("Ganti Gambar Banner")
                }
                if (headerConfig.bannerUri != null) {
                    TextButton(onClick = { onHeaderConfigChange(headerConfig.copy(bannerUri = null)) }) { Text("Default") }
                }
            }
        }

        "icon" -> {
            Text("Logo Aplikasi Utama (Maks. 20 MB, Crop 1:1)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp))) {
                    val iconModel: Any = appSettings.customLauncherIconPath?.takeIf { File(it).exists() }?.let { File(it) } ?: R.drawable.ic_cerolynn_launcher
                    AsyncImage(model = iconModel, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                OutlinedButton(onClick = { appIconPicker.launch("image/*") }, modifier = Modifier.weight(1f)) {
                    Text("Pilih & Crop Logo Baru")
                }
                if (appSettings.customLauncherIconPath != null) {
                    TextButton(onClick = { onAppSettingsChange(appSettings.copy(launcherIconMode = "Default", customLauncherIconPath = null)) }) { Text("Reset") }
                }
            }
        }

        "transisi" -> {
            Text("Kekuatan Blur Perpindahan (${(appSettings.blurStrength * 100).toInt()}%)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Slider(
                value = appSettings.blurStrength,
                onValueChange = { onAppSettingsChange(appSettings.copy(blurStrength = it)) },
                valueRange = 0f..1f
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Mati (0%)", style = MaterialTheme.typography.labelSmall)
                Text("Sedang", style = MaterialTheme.typography.labelSmall)
                Text("Full (100%)", style = MaterialTheme.typography.labelSmall)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Animasi Masuk Fade & Bounce", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Efek muncul dari bawah saat membuka halaman atau menekan Refresh", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = appSettings.entranceAnimEnabled,
                    onCheckedChange = { onAppSettingsChange(appSettings.copy(entranceAnimEnabled = it)) }
                )
            }
        }
    }

    pendingCropTarget?.let { (targetType, uri) ->
        SquareImageCropperDialog(
            sourceUri = uri,
            outputFileNamePrefix = targetType,
            onDismiss = { pendingCropTarget = null },
            onConfirmCropped = { savedPath ->
                if (targetType == "home_logo") {
                    onHeaderConfigChange(headerConfig.copy(customLogoPath = savedPath))
                } else {
                    onAppSettingsChange(appSettings.copy(launcherIconMode = "Custom", customLauncherIconPath = savedPath))
                }
                pendingCropTarget = null
            }
        )
    }
}
