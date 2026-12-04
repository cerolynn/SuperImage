package com.zhenxiang.superimage.ui.mono

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object CerolynnTransitionController {
    var pulseCounter by mutableStateOf(0)
        private set

    fun triggerBlurTransition() {
        pulseCounter++
    }
}

@Composable
fun CerolynnScreenBlurWrapper(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val pulse = CerolynnTransitionController.pulseCounter
    val blurProgress = remember { Animatable(0f) }

    LaunchedEffect(pulse) {
        if (pulse > 0) {
            blurProgress.snapTo(1f)
            blurProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            )
        }
    }

    val p = blurProgress.value
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (p > 0.02f) Modifier.blur((p * 14f).dp) else Modifier)
        ) {
            content()
        }
        if (p > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFA8C7FA).copy(alpha = p * 0.14f),
                                Color(0xFF08090C).copy(alpha = p * 0.42f)
                            )
                        )
                    )
            )
        }
    }
}

fun Modifier.cerolynnInteractiveSink(
    sinkScale: Float = 0.935f,
    delayBeforeActionMs: Long = 105L,
    onClick: () -> Unit
): Modifier = composed {
    val scope = rememberCoroutineScope()
    val scaleAnim = remember { Animatable(1f) }
    val sheenAnim = remember { Animatable(-0.6f) }

    this
        .graphicsLayer {
            scaleX = scaleAnim.value
            scaleY = scaleAnim.value
        }
        .drawWithContent {
            drawContent()
            val pos = sheenAnim.value
            if (pos in -0.5f..1.5f) {
                val startX = size.width * pos
                val startY = size.height * pos
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.24f),
                            Color.Transparent
                        ),
                        start = Offset(startX - size.width * 0.35f, startY - size.height * 0.35f),
                        end = Offset(startX + size.width * 0.35f, startY + size.height * 0.35f)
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
                        sheenAnim.snapTo(-0.5f)
                        sheenAnim.animateTo(1.5f, tween(340, easing = FastOutSlowInEasing))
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
