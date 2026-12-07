package com.zhenxiang.superimage

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.arkivanov.decompose.defaultComponentContext
import com.zhenxiang.superimage.home.CerolynnAssetCache
import com.zhenxiang.superimage.home.CerolynnIconManager
import com.zhenxiang.superimage.home.CerolynnSoundManager
import com.zhenxiang.superimage.home.CerolynnPrefsRepository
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
        val splash = installSplashScreen()
        splash.setOnExitAnimationListener { splashView ->
            (splashView.iconView as? android.widget.ImageView)?.apply {
                setImageResource(R.drawable.ic_cerolynn_notif)
                animate().scaleX(1.12f).scaleY(1.12f).setDuration(95L).withEndAction {
                    animate().scaleX(0.92f).scaleY(0.92f).alpha(0f).setDuration(115L).withEndAction {
                        splashView.remove()
                    }.start()
                }.start()
            } ?: run {
                splashView.view.animate().alpha(0f).setDuration(120L).withEndAction { splashView.remove() }.start()
            }
        }
        super.onCreate(savedInstanceState)
        lifecycleScope.launch { CerolynnAssetCache.prewarm(applicationContext); CerolynnSoundManager.prewarm(applicationContext) }
        handleNotificationIntent(intent)
        val rootComponent = RootComponent(defaultComponentContext())
        setContent {
            ScaffoldDefaults.contentWindowInsets
            val rev = CerolynnPrefsRepository.settingsRevision
            val appSettings = remember(rev) { CerolynnPrefsRepository.loadAppSettings(this) }
            val customAccent = if (appSettings.accentMode == "Custom") Color(appSettings.customAccentHex) else null
            MonoTheme(
                lightMode = DayNightMode.fromDelegateNightMode(delegate.localNightMode).lightMode,
                customAccent = customAccent
            ) {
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
        val appliedLabel = incoming?.getStringExtra("cerolynn_applied_label")
        if (!appliedLabel.isNullOrBlank()) {
            incoming.removeExtra("cerolynn_applied_label")
            CerolynnIconManager.reopenIconPickerOnStart = true
            CerolynnIconManager.justAppliedLabel = appliedLabel
            lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                val keepAlias = CerolynnIconManager.getCurrentEnabledAlias(applicationContext)
                CerolynnIconManager.finalizeOldAliasDisable(applicationContext, keepAlias)
            }
        }
    }
}
