package com.zhenxiang.superimage.home

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.zhenxiang.superimage.R

data class CerolynnAppIconOption(val id: String, val label: String, val aliasClass: String, val resId: Int)

object CerolynnIconManager {
    val options: List<CerolynnAppIconOption> = listOf(
        CerolynnAppIconOption("default", "Default", ".LauncherDefault", R.drawable.ic_cerolynn_app_default),
        CerolynnAppIconOption("icon_1", "Style 1", ".Launcher1", R.drawable.ic_cerolynn_app_1),
        CerolynnAppIconOption("icon_2", "Style 2", ".Launcher2", R.drawable.ic_cerolynn_app_2),
        CerolynnAppIconOption("icon_3", "Style 3", ".Launcher3", R.drawable.ic_cerolynn_app_3),
        CerolynnAppIconOption("icon_4", "Style 4", ".Launcher4", R.drawable.ic_cerolynn_app_4),
        CerolynnAppIconOption("icon_5", "Style 5", ".Launcher5", R.drawable.ic_cerolynn_app_5),
        CerolynnAppIconOption("icon_6", "Style 6", ".Launcher6", R.drawable.ic_cerolynn_app_6),
        CerolynnAppIconOption("icon_7", "Style 7", ".Launcher7", R.drawable.ic_cerolynn_app_7),
        CerolynnAppIconOption("icon_8", "Style 8", ".Launcher8", R.drawable.ic_cerolynn_app_8),
        CerolynnAppIconOption("icon_9", "Style 9", ".Launcher9", R.drawable.ic_cerolynn_app_9),
        CerolynnAppIconOption("icon_10", "Style 10", ".Launcher10", R.drawable.ic_cerolynn_app_10),
        CerolynnAppIconOption("icon_11", "Style 11", ".Launcher11", R.drawable.ic_cerolynn_app_11),
        CerolynnAppIconOption("icon_12", "Style 12", ".Launcher12", R.drawable.ic_cerolynn_app_12),
        CerolynnAppIconOption("icon_13", "Style 13", ".Launcher13", R.drawable.ic_cerolynn_app_13),
        CerolynnAppIconOption("icon_14", "Style 14", ".Launcher14", R.drawable.ic_cerolynn_app_14),
        CerolynnAppIconOption("icon_15", "Style 15", ".Launcher15", R.drawable.ic_cerolynn_app_15),
        CerolynnAppIconOption("icon_16", "Style 16", ".Launcher16", R.drawable.ic_cerolynn_app_16)
    )

    fun resolveResId(iconId: String?): Int =
        options.find { it.id.equals(iconId, ignoreCase = true) }?.resId ?: R.drawable.ic_cerolynn_app_default

    @Volatile var pendingIconId: String? = null

    fun queueLauncherIcon(targetId: String) { pendingIconId = targetId }

    fun flushPendingIconChange(context: Context) {
        val target = pendingIconId ?: return
        pendingIconId = null
        runCatching { applyLauncherIcon(context, target) }
    }

    fun applyLauncherIcon(context: Context, targetId: String) {
        val pm = context.packageManager
        val pkg = context.packageName
        val chosen = options.find { it.id.equals(targetId, ignoreCase = true) } ?: options.first()
        pm.setComponentEnabledSetting(ComponentName(pkg, pkg + chosen.aliasClass), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        options.forEach { opt ->
            if (opt.id != chosen.id) {
                val comp = ComponentName(pkg, pkg + opt.aliasClass)
                if (pm.getComponentEnabledSetting(comp) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                    pm.setComponentEnabledSetting(comp, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
                }
            }
        }
    }
}
