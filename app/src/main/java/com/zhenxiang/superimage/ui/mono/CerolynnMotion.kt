package com.zhenxiang.superimage.ui.mono

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object CerolynnTransitionController {
    var isExiting by mutableStateOf(false)
        private set

    var enterPulse by mutableStateOf(0)
        private set

    private var busy = false

    fun triggerBlurTransition() {
        enterPulse++
    }

    fun runTransition(scope: CoroutineScope, onSwitchScreen: () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            isExiting = true
            delay(185L)
            onSwitchScreen()
            enterPulse++
            delay(35L)
            isExiting = false
            busy = false
        }
    }
}

@Composable
fun CerolynnScreenBlurWrapper(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val exiting = CerolynnTransitionController.isExiting
    val enterPulse = CerolynnTransitionController.enterPulse
    val blurAmount = remember { Animatable(18f) }

    // 1. Blur awal saat pertama kali membuka aplikasi (hilang perlahan selama 1 detik)
    LaunchedEffect(Unit) {
        blurAmount.snapTo(18f)
        blurAmount.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
        )
    }

    // 2. Blur sinkron saat keluar/masuk halaman atau ganti fitur
    LaunchedEffect(exiting, enterPulse) {
        if (exiting) {
            blurAmount.animateTo(
                targetValue = 16f,
                animationSpec = tween(durationMillis = 180, easing = FastOutLinearInEasing)
            )
        } else if (enterPulse > 0) {
            blurAmount.snapTo(14f)
            blurAmount.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
            )
        }
    }

    val exitLift by animateFloatAsState(
        targetValue = if (exiting) -48f else 0f,
        animationSpec = tween(durationMillis = 185, easing = FastOutLinearInEasing)
    )
    val exitAlpha by animateFloatAsState(
        targetValue = if (exiting) 0.15f else 1f,
        animationSpec = tween(durationMillis = 180)
    )

    val currentBlur = blurAmount.value
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = exitLift.dp.toPx()
                    alpha = exitAlpha
                }
                .then(if (currentBlur > 0.2f) Modifier.blur(currentBlur.dp) else Modifier)
        ) {
            content()
        }
        if (currentBlur > 0.2f) {
            val veilAlpha = (currentBlur / 18f).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFA8C7FA).copy(alpha = veilAlpha * 0.12f),
                                Color(0xFF08090C).copy(alpha = veilAlpha * 0.45f)
                            )
                        )
                    )
            )
        }
    }
}

/**
 * Animasi masuk berurutan: fade in + naik dari bawah + sedikit bounce pegas
 */
fun Modifier.cerolynnStaggeredEntrance(
    index: Int,
    triggerKey: Any = Unit
): Modifier = composed {
    val alphaAnim = remember(triggerKey) { Animatable(0f) }
    val offsetYAnim = remember(triggerKey) { Animatable(34f) }
    val scaleAnim = remember(triggerKey) { Animatable(0.95f) }

    LaunchedEffect(triggerKey) {
        delay((index.coerceAtMost(8) * 52L))
        launch {
            alphaAnim.animateTo(1f, tween(durationMillis = 260, easing = FastOutSlowInEasing))
        }
        launch {
            offsetYAnim.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.66f, stiffness = 420f)
            )
        }
        launch {
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.70f, stiffness = 450f)
            )
        }
    }

    this.graphicsLayer {
        alpha = alphaAnim.value
        translationY = offsetYAnim.value.dp.toPx()
        scaleX = scaleAnim.value
        scaleY = scaleAnim.value
    }
}

/**
 * Efek kilauan cahaya putih miring menyapu dari kiri ke kanan (untuk tombol utama)
 */
fun Modifier.cerolynnWhiteBeamSheen(
    autoSweepIntervalMs: Long = 3500L
): Modifier = composed {
    val beamPos = remember { Animatable(-0.4f) }

    LaunchedEffect(autoSweepIntervalMs) {
        if (autoSweepIntervalMs > 0L) {
            delay(700L)
            while (true) {
                beamPos.snapTo(-0.35f)
                beamPos.animateTo(1.35f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
                delay(autoSweepIntervalMs)
            }
        }
    }

    this.drawWithContent {
        drawContent()
        val p = beamPos.value
        if (p in -0.34f..1.34f) {
            val beamWidth = size.width * 0.26f
            val slant = size.height * 0.48f
            val leftX = size.width * p
            val path = Path().apply {
                moveTo(leftX, 0f)
                lineTo(leftX + beamWidth, 0f)
                lineTo(leftX + beamWidth - slant, size.height)
                lineTo(leftX - slant, size.height)
                close()
            }
            drawPath(
                path = path,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.05f),
                        Color.White.copy(alpha = 0.75f),
                        Color.White.copy(alpha = 0.05f)
                    ),
                    startX = leftX - slant,
                    endX = leftX + beamWidth
                )
            )
        }
    }
}

fun Modifier.cerolynnInteractiveSink(
    sinkScale: Float = 0.935f,
    delayBeforeActionMs: Long = 90L,
    onClick: () -> Unit
): Modifier = composed {
    val scope = rememberCoroutineScope()
    val scaleAnim = remember { Animatable(1f) }
    val sheenAnim = remember { Animatable(-0.5f) }

    this
        .graphicsLayer {
            scaleX = scaleAnim.value
            scaleY = scaleAnim.value
        }
        .drawWithContent {
            drawContent()
            val pos = sheenAnim.value
            if (pos in -0.45f..1.45f) {
                val beamW = size.width * 0.24f
                val slant = size.height * 0.42f
                val leftX = size.width * pos
                val path = Path().apply {
                    moveTo(leftX, 0f)
                    lineTo(leftX + beamW, 0f)
                    lineTo(leftX + beamW - slant, size.height)
                    lineTo(leftX - slant, size.height)
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.32f), Color.Transparent),
                        startX = leftX - slant,
                        endX = leftX + beamW
                    )
                )
            }
        }
        .pointerInput(onClick) {
            detectTapGestures(
                onPress = {
                    scope.launch {
                        scaleAnim.animateTo(sinkScale, spring(dampingRatio = 0.65f, stiffness = 700f))
                    }
                    scope.launch {
                        sheenAnim.snapTo(-0.4f)
                        sheenAnim.animateTo(1.4f, tween(360, easing = FastOutSlowInEasing))
                    }
                    val released = tryAwaitRelease()
                    scope.launch {
                        scaleAnim.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 500f))
                    }
                    if (released) {
                        scope.launch {
                            delay(delayBeforeActionMs)
                            onClick()
                        }
                    }
                }
            )
        }
}
