package com.zhenxiang.superimage.home

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.arkivanov.essenty.lifecycle.ext.collectAsStateWithLifecycle
import com.zhenxiang.superimage.BuildConfig
import com.zhenxiang.superimage.R
import com.zhenxiang.superimage.shared.model.Changelog
import com.zhenxiang.superimage.shared.model.DataState
import com.zhenxiang.superimage.ui.mono.MonoAlertDialog
import com.zhenxiang.superimage.ui.mono.MonoCloseDialogButton
import com.zhenxiang.superimage.ui.theme.spacing
import com.zhenxiang.superimage.ui.utils.RowSpacer
import com.zhenxiang.superimage.work.RealESRGANWorker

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

    var activeFeature by remember { mutableStateOf<FeatureCardItem?>(null) }
    val selectedImageState by viewModel.selectedImageFlow.collectAsStateWithLifecycle()

    LaunchedEffect(selectedImageState) {
        if (selectedImageState is DataState.Success && activeFeature == null) {
            activeFeature = CerolynnPrefsRepository.hardcodedFeatures.first()
        }
    }

    val currentFeature = activeFeature
    if (currentFeature == null) {
        FeatureHubScreen(
            navigation = component.navigation,
            onFeatureSelected = { chosenFeature ->
                viewModel.selectedUpscalingModelFlow.tryEmit(chosenFeature.defaultModel)
                activeFeature = chosenFeature
            }
        )
    } else {
        FeatureWorkspaceScreen(feature = currentFeature, viewModel = viewModel, onBack = { activeFeature = null })
    }

    val workProgressState by viewModel.workProgressFlow.collectAsStateWithLifecycle()
    var minimizedToBackground by remember { mutableStateOf(false) }

    // Munculkan lagi otomatis saat status berubah jadi Success / Failed
    LaunchedEffect(workProgressState?.second) {
        if (workProgressState?.second !is RealESRGANWorker.Progress.Running) {
            minimizedToBackground = false
        }
    }

    workProgressState?.let {
        if (!minimizedToBackground) {
            UpscalingWork(
                inputData = it.first,
                progress = it.second,
                onDismissRequest = {
                    viewModel.consumeWorkCompleted()
                    if (it.second is RealESRGANWorker.Progress.Success) {
                        if (viewModel.hasMoreBatchItems()) viewModel.startNextBatchItem()
                        else viewModel.clearSelectedImage()
                    }
                },
                onMinimizeToBackground = { minimizedToBackground = true },
                onCancelClicked = { viewModel.cancelWork() },
                onRetryClicked = { viewModel.upscale() },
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
