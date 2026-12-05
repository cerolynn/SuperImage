package com.zhenxiang.superimage.ui.mono

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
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
                delay(145L)
                onSwitchScreen()
                enterPulse++
                delay(25L)
            } finally {
                isExiting = false
                busy = false
            }
        }
    }
}

@Composable
fun CerolynnScreenBlurWrapper(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val settings = remember(CerolynnTransitionController.enterPulse) { CerolynnPrefsRepository.loadAppSettings(context) }
    val maxBlur = settings.blurIntensity.coerceIn(0f, 36f)
    val exiting = CerolynnTransitionController.isExiting
    val enterPulse = CerolynnTransitionController.enterPulse
    val blurAmount = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        if (maxBlur > 0.5f) {
            blurAmount.snapTo(maxBlur * 0.65f)
            blurAmount.animateTo(0f, tween(600, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(exiting, enterPulse) {
        if (maxBlur <= 0.5f) blurAmount.snapTo(0f)
        else if (exiting) blurAmount.animateTo(maxBlur * 0.6f, tween(140, easing = FastOutLinearInEasing))
        else if (enterPulse > 0) {
            blurAmount.snapTo(maxBlur * 0.6f)
            blurAmount.animateTo(0f, tween(230, easing = FastOutSlowInEasing))
        }
    }

    val exitLift by animateFloatAsState(if (exiting) -28f else 0f, tween(140, easing = FastOutLinearInEasing))
    val exitAlpha by animateFloatAsState(if (exiting) 0.25f else 1f, tween(140))
    val currentBlur = blurAmount.value

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = exitLift.dp.toPx(); alpha = exitAlpha }
                .then(if (currentBlur > 0.35f) Modifier.blur(currentBlur.dp) else Modifier)
        ) { content() }
    }
}

fun Modifier.cerolynnStaggeredEntrance(index: Int, triggerKey: Any = Unit): Modifier = composed {
    val alphaAnim = remember(triggerKey) { Animatable(0f) }
    val offsetYAnim = remember(triggerKey) { Animatable(26f) }
    val scaleAnim = remember(triggerKey) { Animatable(0.96f) }
    LaunchedEffect(triggerKey) {
        delay((index.coerceAtMost(8) * 42L))
        launch { alphaAnim.animateTo(1f, tween(230, easing = FastOutSlowInEasing)) }
        launch { offsetYAnim.animateTo(0f, spring(0.68f, 440f)) }
        launch { scaleAnim.animateTo(1f, spring(0.72f, 460f)) }
    }
    this.graphicsLayer {
        alpha = alphaAnim.value; translationY = offsetYAnim.value.dp.toPx()
        scaleX = scaleAnim.value; scaleY = scaleAnim.value
    }
}

fun Modifier.cerolynnWhiteBeamSheen(autoSweepIntervalMs: Long = 3500L): Modifier = composed {
    val beamPos = remember { Animatable(-0.5f) }
    LaunchedEffect(autoSweepIntervalMs) {
        if (autoSweepIntervalMs > 0L) {
            delay(700L)
            while (true) {
                beamPos.snapTo(-0.4f)
                beamPos.animateTo(1.4f, tween(520, easing = FastOutSlowInEasing))
                delay(autoSweepIntervalMs)
            }
        }
    }
    this.clipToBounds().drawWithContent {
        drawContent()
        val p = beamPos.value
        if (p in -0.35f..1.35f) {
            val w = size.width * 0.24f; val slant = size.height * 0.44f; val x = size.width * p
            val path = Path().apply { moveTo(x, 0f); lineTo(x + w, 0f); lineTo(x + w - slant, size.height); lineTo(x - slant, size.height); close() }
            drawPath(path, Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.6f), Color.Transparent), x - slant, x + w))
        }
    }
}

fun Modifier.cerolynnInteractiveSink(sinkScale: Float = 0.94f, delayBeforeActionMs: Long = 80L, onClick: () -> Unit): Modifier = composed {
    val scope = rememberCoroutineScope()
    val scaleAnim = remember { Animatable(1f) }
    val sheenAnim = remember { Animatable(-0.6f) }
    this.clipToBounds().graphicsLayer { scaleX = scaleAnim.value; scaleY = scaleAnim.value }
        .drawWithContent {
            drawContent()
            val pos = sheenAnim.value
            if (pos in -0.45f..1.45f) {
                val w = size.width * 0.22f; val slant = size.height * 0.38f; val x = size.width * pos
                val path = Path().apply { moveTo(x, 0f); lineTo(x + w, 0f); lineTo(x + w - slant, size.height); lineTo(x - slant, size.height); close() }
                drawPath(path, Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.26f), Color.Transparent), x - slant, x + w))
            }
        }
        .pointerInput(onClick) {
            detectTapGestures(onPress = {
                scope.launch { scaleAnim.animateTo(sinkScale, spring(0.65f, 700f)) }
                scope.launch { sheenAnim.snapTo(-0.45f); sheenAnim.animateTo(1.45f, tween(340, easing = FastOutSlowInEasing)) }
                val released = tryAwaitRelease()
                scope.launch { scaleAnim.animateTo(1f, spring(0.6f, 500f)) }
                if (released) scope.launch { delay(delayBeforeActionMs); onClick() }
            })
        }
}
