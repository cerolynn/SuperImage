package com.zhenxiang.superimage.work

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.flow.MutableStateFlow

object CerolynnPauseController {
    val isPaused = MutableStateFlow(false)

    fun togglePause(): Boolean {
        val next = !isPaused.value
        isPaused.value = next
        return next
    }

    fun reset() {
        isPaused.value = false
    }
}

class CerolynnPauseReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE_PAUSE) {
            CerolynnPauseController.togglePause()
        }
    }

    companion object {
        const val ACTION_TOGGLE_PAUSE = "com.zhenxiang.superimage.ACTION_TOGGLE_PAUSE"
    }
}
