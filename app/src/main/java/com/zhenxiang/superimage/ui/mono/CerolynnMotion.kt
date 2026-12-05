package com.zhenxiang.superimage.ui.mono

import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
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
                delay(120L)
                onSwitchScreen()
                enterPulse++
                delay(20L)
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
    val exitLift by animateFloatAsState(if (exiting) -22f else 0f, tween(120, easing = FastOutLinearInEasing))
    val exitAlpha by animateFloatAsState(if (exiting) 0.2f else 1f, tween(120))
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { translationY = exitLift.dp.toPx(); alpha = exitAlpha }
    ) { content() }
}

fun Modifier.cerolynnStaggeredEntrance(index: Int, triggerKey: Any = Unit): Modifier = composed {
    val alphaAnim = remember(triggerKey) { Animatable(0f) }
    val offsetYAnim = remember(triggerKey) { Animatable(24f) }
    val scaleAnim = remember(triggerKey) { Animatable(0.96f) }
    LaunchedEffect(triggerKey) {
        delay((index.coerceAtMost(8) * 38L))
        launch { alphaAnim.animateTo(1f, tween(210, easing = FastOutSlowInEasing)) }
        launch { offsetYAnim.animateTo(0f, spring(0.68f, 450f)) }
        launch { scaleAnim.animateTo(1f, spring(0.72f, 470f)) }
    }
    this.graphicsLayer {
        alpha = alphaAnim.value; translationY = offsetYAnim.value.dp.toPx()
        scaleX = scaleAnim.value; scaleY = scaleAnim.value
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

fun Modifier.cerolynnInteractiveSink(sinkScale: Float = 0.94f, delayBeforeActionMs: Long = 70L, onClick: () -> Unit): Modifier = composed {
    val scope = rememberCoroutineScope()
    val scaleAnim = remember { Animatable(1f) }
    this.graphicsLayer { scaleX = scaleAnim.value; scaleY = scaleAnim.value }
        .pointerInput(onClick) {
            detectTapGestures(onPress = {
                scope.launch { scaleAnim.animateTo(sinkScale, spring(0.65f, 700f)) }
                val released = tryAwaitRelease()
                scope.launch { scaleAnim.animateTo(1f, spring(0.6f, 500f)) }
                if (released) scope.launch { delay(delayBeforeActionMs); onClick() }
            })
        }
}
