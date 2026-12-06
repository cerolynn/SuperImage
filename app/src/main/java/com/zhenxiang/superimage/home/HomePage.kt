package com.zhenxiang.superimage.home
import androidx.compose.foundation.background

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.*
import androidx.compose.animation.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.arkivanov.essenty.lifecycle.ext.collectAsStateWithLifecycle
import com.zhenxiang.superimage.BuildConfig
import com.zhenxiang.superimage.R
import com.zhenxiang.superimage.shared.model.Changelog
import com.zhenxiang.superimage.ui.mono.MonoAlertDialog
import com.zhenxiang.superimage.ui.mono.MonoCloseDialogButton
import com.zhenxiang.superimage.ui.theme.spacing
import com.zhenxiang.superimage.ui.utils.RowSpacer
import com.zhenxiang.superimage.work.RealESRGANWorker
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

object CerolynnProgressLock {
    // Dikunci otomatis saat "Jalan di latar belakang" ditekan; hanya terbuka saat diklik dari notifikasi atas
    val isLockedInBackground = MutableStateFlow(false)
    val activeStatusVerb = MutableStateFlow("Mempertajam")

    fun lockToBackground() {
        isLockedInBackground.value = true
    }

    fun unlockFromNotification() {
        isLockedInBackground.value = false
    }
}

@Composable
fun HomePage(component: HomePageComponent) = component.viewModel.let { viewModel ->
    val requestPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val openOutputImageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { viewModel.consumeWorkCompleted() }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val context = LocalContext.current
        LaunchedEffect(Unit) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val pageContext = LocalContext.current
    val workStateEarly by viewModel.workProgressFlow.collectAsStateWithLifecycle()
    val isSuccessState = workStateEarly?.second is RealESRGANWorker.Progress.Success
    val isWorkingNow = workStateEarly != null && !isSuccessState
    LaunchedEffect(isWorkingNow, isSuccessState) {
        if (isWorkingNow) CerolynnAssetCache.onUpscaleStarted(pageContext)
        else CerolynnAssetCache.onUpscaleFinished(pageContext)
    }
    val navScope = rememberCoroutineScope()
    var activeFeature by remember { mutableStateOf<FeatureCardItem?>(null) }
    var lastRenderedFeature by remember { mutableStateOf<FeatureCardItem?>(null) }
    var isWorkspaceExiting by remember { mutableStateOf(false) }
    var hubReturnPulse by remember { mutableStateOf(0) }
    if (activeFeature != null) lastRenderedFeature = activeFeature
    val isWorkspaceOpen = activeFeature != null

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (!isWorkspaceOpen) {
            FeatureHubScreen(
                navigation = component.navigation,
                isHubVisible = !isWorkingNow,
                externalRefreshPulse = hubReturnPulse,
                onFeatureSelected = { chosenFeature ->
                    val defaultBrain = AiBrainRegistry.brainsForFeature(chosenFeature.id).first()
                    defaultBrain.esrganModel?.let { viewModel.selectedUpscalingModelFlow.tryEmit(it) }
                    CerolynnProgressLock.activeStatusVerb.value = chosenFeature.statusVerb
                    isWorkspaceExiting = false
                    activeFeature = chosenFeature
                }
            )
        }
        AnimatedVisibility(
            visible = isWorkspaceOpen,
            enter = EnterTransition.None,
            exit = fadeOut(tween(45))
        ) {
            lastRenderedFeature?.let { targetFeature ->
                FeatureWorkspaceScreen(
                    feature = targetFeature,
                    viewModel = viewModel,
                    isExiting = isWorkspaceExiting,
                    onBack = {
                        if (!isWorkspaceExiting) {
                            navScope.launch {
                                isWorkspaceExiting = true
                                delay(145L)
                                activeFeature = null
                                delay(45L)
                                isWorkspaceExiting = false
                                hubReturnPulse++
                            }
                        }
                    }
                )
            }
        }
    }

    val workProgressState by viewModel.workProgressFlow.collectAsStateWithLifecycle()
    val lockedInBackground by CerolynnProgressLock.isLockedInBackground.collectAsStateWithLifecycle()

    workProgressState?.let {
        if (!lockedInBackground) {
            UpscalingWork(
                inputData = it.first,
                progress = it.second,
                onDismissRequest = {
                    CerolynnProgressLock.unlockFromNotification()
                    viewModel.consumeWorkCompleted()
                    if (it.second is RealESRGANWorker.Progress.Success) {
                        if (viewModel.hasMoreBatchItems()) viewModel.startNextBatchItem()
                        else viewModel.clearSelectedImage()
                    }
                },
                onMinimizeToBackground = {
                    CerolynnProgressLock.lockToBackground()
                },
                onCancelClicked = {
                    CerolynnProgressLock.unlockFromNotification()
                    viewModel.cancelWork()
                },
                onRetryClicked = {
                    CerolynnProgressLock.unlockFromNotification()
                    viewModel.upscale()
                },
                onOpenOutputImageClicked = { intent -> openOutputImageLauncher.launch(intent) }
            )
        }
    }

    val showChangelogState by viewModel.showChangelogFlow.collectAsStateWithLifecycle()
    ChangelogDialog(showChangelogState) { viewModel.showChangelogFlow.tryEmit(Changelog.Hide) }
}

@Composable
private fun ChangelogDialog(changelog: Changelog, onDismissRequest: () -> Unit) {
    if (changelog != Changelog.Hide) {
        MonoAlertDialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(dismissOnClickOutside = true, usePlatformDefaultWidth = false),
            title = { Text(stringResource(id = R.string.changelog_dialog_title)) },
            content = { padding, _ ->
                LazyColumn(modifier = Modifier.weight(1f, false), contentPadding = padding) {
                    item { Text(stringResource(id = R.string.version_template, BuildConfig.VERSION_NAME), modifier = Modifier.padding(bottom = MaterialTheme.spacing.level3)) }
                    if (changelog is Changelog.Show) items(changelog.items) { Text(stringResource(id = R.string.changelog_item_template, it)) }
                }
            },
            buttons = { RowSpacer(); MonoCloseDialogButton(onDismissRequest) }
        )
    }
}
