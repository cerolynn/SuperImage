package com.zhenxiang.superimage

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ScaffoldDefaults
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.arkivanov.decompose.defaultComponentContext
import com.zhenxiang.superimage.home.CerolynnProgressLock
import com.zhenxiang.superimage.navigation.RootComponent
import com.zhenxiang.superimage.navigation.RootNavigation
import com.zhenxiang.superimage.ui.daynight.DayNightManager
import com.zhenxiang.superimage.ui.daynight.DayNightMode
import com.zhenxiang.superimage.ui.theme.MonoTheme
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

class MainActivity : AppCompatActivity() {

    private val dayNightManager by inject<DayNightManager>()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        lifecycleScope.launch {
            dayNightManager.themeModeFlow.collect {
                delegate.localNightMode = it.delegateNightMode
            }
        }
        installSplashScreen()
        super.onCreate(savedInstanceState)
        handleNotificationIntent(intent)
        val rootComponent = RootComponent(defaultComponentContext())
        setContent {
            ScaffoldDefaults.contentWindowInsets
            MonoTheme(DayNightMode.fromDelegateNightMode(delegate.localNightMode).lightMode) {
                RootNavigation(rootComponent)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(incoming: Intent?) {
        if (incoming?.getBooleanExtra("cerolynn_open_progress", false) == true) {
            CerolynnProgressLock.unlockFromNotification()
        }
    }
}
