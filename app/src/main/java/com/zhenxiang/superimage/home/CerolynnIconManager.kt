package com.zhenxiang.superimage.home

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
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

    @Volatile var reopenIconPickerOnStart: Boolean = false
    @Volatile var justAppliedLabel: String? = null

    fun resolveResId(iconId: String?): Int =
        options.find { it.id.equals(iconId, ignoreCase = true) }?.resId ?: R.drawable.ic_cerolynn_app_default

    fun getCurrentEnabledAlias(context: Context): String {
        val pm = context.packageManager
        val pkg = context.packageName
        return options.find { opt ->
            val st = pm.getComponentEnabledSetting(ComponentName(pkg, pkg + opt.aliasClass))
            st == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                (opt.id == "default" && st == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        }?.aliasClass ?: ".LauncherDefault"
    }

    fun switchIconWithoutCrash(activity: Activity, targetId: String): Boolean {
        val pm = activity.packageManager
        val pkg = activity.packageName
        val chosen = options.find { it.id.equals(targetId, ignoreCase = true) } ?: options.first()
        val oldAlias = getCurrentEnabledAlias(activity)
        if (oldAlias == chosen.aliasClass) return false

        pm.setComponentEnabledSetting(
            ComponentName(pkg, pkg + chosen.aliasClass),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
        val relaunch = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(pkg, pkg + chosen.aliasClass)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            putExtra("cerolynn_disable_old_alias", oldAlias)
            putExtra("cerolynn_applied_label", chosen.label)
        }
        activity.startActivity(relaunch)
        activity.finish()
        @Suppress("DEPRECATION")
        activity.overridePendingTransition(0, 0)
        return true
    }

    fun finalizeOldAliasDisable(context: Context, keepAlias: String) {
        val pm = context.packageManager
        val pkg = context.packageName
        options.forEach { opt ->
            if (opt.aliasClass != keepAlias) {
                val comp = ComponentName(pkg, pkg + opt.aliasClass)
                if (pm.getComponentEnabledSetting(comp) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                    pm.setComponentEnabledSetting(comp, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
                }
            }
        }
    }
}
