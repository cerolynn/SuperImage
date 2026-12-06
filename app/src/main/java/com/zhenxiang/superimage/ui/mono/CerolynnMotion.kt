package com.zhenxiang.superimage.ui.mono

import android.os.Build
import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.zhenxiang.superimage.home.CerolynnPrefsRepository
import com.zhenxiang.superimage.home.CerolynnSoundManager
import kotlinx.coroutines.*

object CerolynnTransitionController {
    var isExiting by mutableStateOf(false); private set
    var enterPulse by mutableStateOf(0); private set
    private var busy = false

    fun triggerBlurTransition() { enterPulse++ }

    fun runTransition(scope: CoroutineScope, onSwitchScreen: () -> Unit) {
        if (busy) { onSwitchScreen(); return }
        busy = true
        scope.launch {
            try {
                isExiting = true
                delay(65L)
                isExiting = false
                onSwitchScreen()
                enterPulse++
            } finally {
                isExiting = false
                busy = false
            }
        }
    }
}

@Composable
fun CerolynnScreenBlurWrapper(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val exiting = CerolynnTransitionController.isExiting
    val pulse = CerolynnTransitionController.enterPulse
    val enterOffset = remember(pulse) { Animatable(if (pulse > 0) 22f else 0f) }
    LaunchedEffect(pulse) {
        if (pulse > 0) enterOffset.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 540f))
    }
    val exitLift by animateFloatAsState(if (exiting) -20f else 0f, tween(80, easing = FastOutLinearInEasing))
    val exitAlpha by animateFloatAsState(if (exiting) 0.92f else 1f, tween(80))
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = (exitLift + enterOffset.value).dp.toPx()
                alpha = exitAlpha
            }
    ) { content() }
}

fun Modifier.cerolynnStaggeredEntrance(index: Int, triggerKey: Any = Unit): Modifier = composed {
    val context = LocalContext.current
    val rev = CerolynnPrefsRepository.settingsRevision
    val animEnabled = remember(rev) { CerolynnPrefsRepository.loadAppSettings(context).entranceAnimEnabled }
    if (!animEnabled) return@composed this

    val progress = remember(triggerKey) { Animatable(0f) }
    LaunchedEffect(triggerKey) {
        val stagger = (index.coerceAtMost(7) * 28L)
        if (stagger > 0L) delay(stagger)
        progress.animateTo(1f, spring(dampingRatio = 0.76f, stiffness = 520f))
    }
    this.graphicsLayer {
        val p = progress.value.coerceIn(0f, 1.08f)
        alpha = p.coerceIn(0f, 1f)
        translationY = ((1f - p) * 20f).dp.toPx()
        val s = 0.965f + (0.035f * p)
        scaleX = s; scaleY = s
    }
}

fun Modifier.cerolynnWhiteBeamSheen(
    autoSweepIntervalMs: Long = 3500L,
    enabled: Boolean = true,
    sheenColor: Color = Color.White
): Modifier = if (!enabled) this else composed {
    val beamPos = remember { Animatable(-0.5f) }
    var pressPulse by remember { mutableStateOf(0) }
    LaunchedEffect(autoSweepIntervalMs, pressPulse) {
        if (pressPulse > 0) {
            beamPos.snapTo(-0.4f)
            beamPos.animateTo(1.4f, tween(450, easing = FastOutSlowInEasing))
        }
        if (autoSweepIntervalMs > 0L) {
            delay(if (pressPulse > 0) autoSweepIntervalMs else 700L)
            while (true) {
                beamPos.snapTo(-0.4f)
                beamPos.animateTo(1.4f, tween(520, easing = FastOutSlowInEasing))
                delay(autoSweepIntervalMs)
            }
        }
    }
    this.clipToBounds()
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val ev = awaitPointerEvent()
                    if (ev.changes.any { it.pressed && !it.previousPressed }) pressPulse++
                }
            }
        }
        .drawWithContent {
            drawContent()
            val p = beamPos.value
            if (p in -0.35f..1.35f) {
                val w = size.width * 0.24f; val slant = size.height * 0.44f; val x = size.width * p
                val path = Path().apply { moveTo(x, 0f); lineTo(x + w, 0f); lineTo(x + w - slant, size.height); lineTo(x - slant, size.height); close() }
                drawPath(path, Brush.horizontalGradient(listOf(Color.Transparent, sheenColor.copy(alpha = 0.62f), Color.Transparent), x - slant, x + w))
            }
        }
}

fun Modifier.cerolynnInteractiveSink(
    sinkScale: Float = 0.94f,
    delayBeforeActionMs: Long = 70L,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier = composed {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scaleAnim = remember { Animatable(1f) }
    var longPressed by remember { mutableStateOf(false) }
    this.graphicsLayer { scaleX = scaleAnim.value; scaleY = scaleAnim.value }
        .pointerInput(onClick, onLongClick) {
            detectTapGestures(
                onLongPress = if (onLongClick != null) {
                    {
                        longPressed = true
                        scope.launch { scaleAnim.animateTo(1f, spring(0.6f, 500f)) }
                        onLongClick()
                    }
                } else null,
                onPress = {
                    longPressed = false
                    CerolynnSoundManager.playTap(context)
                    scope.launch { scaleAnim.animateTo(sinkScale, spring(0.65f, 700f)) }
                    val released = tryAwaitRelease()
                    scope.launch { scaleAnim.animateTo(1f, spring(0.6f, 500f)) }
                    if (released && !longPressed) scope.launch { delay(delayBeforeActionMs); onClick() }
                }
            )
        }
}


fun Modifier.cerolynnCategoryChipSink(
    sinkScale: Float = 0.93f,
    delayBeforeActionMs: Long = 45L,
    onLongClick: (() -> Unit)?,
    onClick: () -> Unit
): Modifier = composed {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scaleAnim = remember { Animatable(1f) }
    var longPressed by remember { mutableStateOf(false) }
    this.graphicsLayer { scaleX = scaleAnim.value; scaleY = scaleAnim.value }
        .pointerInput(onClick, onLongClick) {
            detectTapGestures(
                onLongPress = if (onLongClick != null) {
                    {
                        longPressed = true
                        scope.launch { scaleAnim.animateTo(1f, spring(0.6f, 500f)) }
                        onLongClick()
                    }
                } else null,
                onPress = {
                    longPressed = false
                    CerolynnSoundManager.playTap(context)
                    scope.launch { scaleAnim.animateTo(sinkScale, spring(0.65f, 700f)) }
                    val released = tryAwaitRelease()
                    scope.launch { scaleAnim.animateTo(1f, spring(0.6f, 500f)) }
                    if (released && !longPressed) scope.launch { delay(delayBeforeActionMs); onClick() }
                }
            )
        }
}
