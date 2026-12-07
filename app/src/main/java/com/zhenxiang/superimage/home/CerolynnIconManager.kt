package com.zhenxiang.superimage.home

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.zhenxiang.superimage.R

data class CerolynnAppIconOption(val id: String, val label: String, val aliasClass: String, val resId: Int)

object CerolynnIconManager {
    private fun iconResFor(idx: Int): Int = when (idx) {
        1 -> R.drawable.ic_cerolynn_app_1; 2 -> R.drawable.ic_cerolynn_app_2
        3 -> R.drawable.ic_cerolynn_app_3; 4 -> R.drawable.ic_cerolynn_app_4
        5 -> R.drawable.ic_cerolynn_app_5; 6 -> R.drawable.ic_cerolynn_app_6
        7 -> R.drawable.ic_cerolynn_app_7; 8 -> R.drawable.ic_cerolynn_app_8
        9 -> R.drawable.ic_cerolynn_app_9; 10 -> R.drawable.ic_cerolynn_app_10
        11 -> R.drawable.ic_cerolynn_app_11; 12 -> R.drawable.ic_cerolynn_app_12
        13 -> R.drawable.ic_cerolynn_app_13; 14 -> R.drawable.ic_cerolynn_app_14
        15 -> R.drawable.ic_cerolynn_app_15; else -> R.drawable.ic_cerolynn_app_16
    }

    val options: List<CerolynnAppIconOption> = listOf(
        CerolynnAppIconOption("default", "Default", ".LauncherDefault", R.drawable.ic_cerolynn_app_default)
    ) + (1..16).map { CerolynnAppIconOption("icon_$it", "Style $it", ".Launcher$it", iconResFor(it)) }

    @Volatile private var sessionTaskAlias: String? = null
    @Volatile private var latestChosenAlias: String? = null

    fun resolveResId(iconId: String?): Int =
        options.find { it.id.equals(iconId, ignoreCase = true) }?.resId ?: R.drawable.ic_cerolynn_app_default

    fun prepareLauncherIcon(context: Context, targetId: String) {
        val pm = context.packageManager
        val pkg = context.packageName
        val chosen = options.find { it.id.equals(targetId, ignoreCase = true) } ?: options.first()
        if (sessionTaskAlias == null) {
            sessionTaskAlias = options.find { opt ->
                val st = pm.getComponentEnabledSetting(ComponentName(pkg, pkg + opt.aliasClass))
                st == PackageManager.COMPONENT_ENABLED_STATE_ENABLED || (opt.id == "default" && st == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            }?.aliasClass ?: ".LauncherDefault"
        }
        latestChosenAlias = chosen.aliasClass
        pm.setComponentEnabledSetting(ComponentName(pkg, pkg + chosen.aliasClass), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        options.forEach { opt ->
            if (opt.id != chosen.id && opt.aliasClass != sessionTaskAlias) {
                val comp = ComponentName(pkg, pkg + opt.aliasClass)
                if (pm.getComponentEnabledSetting(comp) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                    pm.setComponentEnabledSetting(comp, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
                }
            }
        }
    }

    fun flushPendingIconChange(context: Context) {
        val oldAlias = sessionTaskAlias ?: return
        val newAlias = latestChosenAlias
        sessionTaskAlias = null
        if (newAlias != null && oldAlias != newAlias) {
            runCatching {
                context.packageManager.setComponentEnabledSetting(
                    ComponentName(context.packageName, context.packageName + oldAlias),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }
}
