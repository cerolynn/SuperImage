package com.zhenxiang.superimage.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.arkivanov.decompose.extensions.compose.LocalLifecycleOwner
import com.arkivanov.decompose.extensions.compose.jetbrains.stack.Children
import com.zhenxiang.superimage.home.HomePage
import com.zhenxiang.superimage.settings.SettingsPage
import com.zhenxiang.superimage.ui.mono.CerolynnGlobalTouchOverlay
import com.zhenxiang.superimage.ui.mono.CerolynnScreenBlurWrapper

@Composable
fun RootNavigation(rootComponent: RootComponent) = CerolynnGlobalTouchOverlay {
    CerolynnScreenBlurWrapper {
    Children(rootComponent.childStack) {
        val child = it.instance
        CompositionLocalProvider(LocalLifecycleOwner provides child.component) {
            when (child) {
                is RootComponent.Child.Home -> HomePage(child.component)
                is RootComponent.Child.Settings -> SettingsPage(child.component)
            }
        }
    }
}
}
