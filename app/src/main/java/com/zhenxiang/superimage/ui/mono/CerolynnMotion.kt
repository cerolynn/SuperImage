package com.zhenxiang.superimage.ui.mono
import androidx.compose.foundation.background
import kotlin.math.sin
import kotlin.math.cos
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.Canvas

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
    var hasCompletedFirstLaunch by mutableStateOf(false)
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
                delay(45L)
                isExiting = false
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
    Box(modifier = modifier.fillMaxSize()) { content() }
}

val LocalCerolynnExiting = compositionLocalOf { false }

fun Modifier.cerolynnStaggeredEntrance(
    index: Int,
    triggerKey: Any = Unit,
    isExiting: Boolean = false
): Modifier = composed {
    val context = LocalContext.current
    val rev = CerolynnPrefsRepository.settingsRevision
    val animEnabled = remember(rev) { CerolynnPrefsRepository.loadAppSettings(context).entranceAnimEnabled }
    if (!animEnabled) return@composed this

    val enterProg = remember(triggerKey) { Animatable(0f) }
    val exitProg = remember(triggerKey) { Animatable(0f) }

    LaunchedEffect(triggerKey) {
        val initialHold = if (!CerolynnTransitionController.hasCompletedFirstLaunch) {
            CerolynnTransitionController.hasCompletedFirstLaunch = true
            115L
        } else 0L
        val stagger = initialHold + (index.coerceAtMost(8) * 28L)
        if (stagger > 0L) delay(stagger)
        enterProg.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = 490f))
    }

    val effectiveExiting = isExiting || LocalCerolynnExiting.current
    LaunchedEffect(effectiveExiting) {
        if (effectiveExiting) {
            val outStagger = (index.coerceAtMost(8) * 18L)
            if (outStagger > 0L) delay(outStagger)
            exitProg.animateTo(1f, tween(120, easing = FastOutLinearInEasing))
        } else {
            exitProg.snapTo(0f)
        }
    }

    this.graphicsLayer {
        val p = enterProg.value.coerceIn(0f, 1.08f)
        val e = exitProg.value.coerceIn(0f, 1f)
        val baseAlpha = p.coerceIn(0f, 1f)
        val baseScale = 0.935f + (0.065f * p)
        alpha = (baseAlpha * (1f - e)).coerceIn(0f, 1f)
        val s = baseScale * (1f - (0.11f * e))
        scaleX = s
        scaleY = s
        translationY = ((1f - p) * 24f).dp.toPx()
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
    val context = LocalContext.current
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
                                        scope.launch { scaleAnim.animateTo(sinkScale, spring(0.65f, 700f)) }
                    val released = tryAwaitRelease()
                    scope.launch { scaleAnim.animateTo(1f, spring(0.6f, 500f)) }
                    if (released && !longPressed) scope.launch { delay(delayBeforeActionMs); onClick() }
                }
            )
        }
}

private data class CerolynnTouchRipple(val id: Long, val pos: Offset)

@Composable
fun CerolynnGlobalTouchOverlay(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val rev = CerolynnPrefsRepository.settingsRevision
    val appSettings = remember(rev) { CerolynnPrefsRepository.loadAppSettings(context) }
    val ripples = remember { mutableStateListOf<CerolynnTouchRipple>() }
    val triPath = remember { Path() }
    var nextId by remember { mutableStateOf(1L) }

    val themePrimary = MaterialTheme.colorScheme.primary
    val themeSecondary = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(appSettings.touchAnimTemplate, appSettings.touchSoundMode, appSettings.touchAnimHaptic) {
                awaitPointerEventScope {
                    val seenDown = HashSet<Long>()
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        for (change in event.changes) {
                            val pid = change.id.value
                            if (change.pressed) {
                                if (seenDown.add(pid)) {
                                    CerolynnSoundManager.playTap(context)
                                    val tpl = appSettings.touchAnimTemplate
                                    if (tpl != "Off" && tpl != "None") {
                                        if (appSettings.touchAnimHaptic) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        if (ripples.size >= 6) ripples.removeAt(0)
                                        ripples.add(CerolynnTouchRipple(nextId++, change.position))
                                    }
                                }
                            } else {
                                seenDown.remove(pid)
                            }
                        }
                    }
                }
            }
    ) {
        content()
        if (ripples.isNotEmpty()) {
            val baseC1 = if (appSettings.touchAnimColorMode == "Global") {
                if (appSettings.accentMode == "Custom") Color(appSettings.customAccentHex) else themePrimary
            } else Color(0xFF38BDF8)
            val baseC2 = if (appSettings.touchAnimColorMode == "Global") themeSecondary else Color(0xFFA855F7)
            val c1 = if (appSettings.touchAnimInvertColors) baseC2 else baseC1
            val c2 = if (appSettings.touchAnimInvertColors) baseC1 else baseC2
            val sizeScale = appSettings.touchAnimSize
            val speedScale = appSettings.touchAnimSpeed
            val glow = appSettings.touchAnimGlow
            val isCrystal = appSettings.touchAnimTemplate == "Crystal"

            ripples.forEach { ripple ->
                key(ripple.id) {
                    val prog = remember { Animatable(0f) }
                    LaunchedEffect(ripple.id) {
                        val durMs = (440f / speedScale).toInt().coerceIn(220, 760)
                        prog.animateTo(1f, tween(durMs, easing = LinearOutSlowInEasing))
                        ripples.remove(ripple)
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val p = prog.value
                        val fade = ((1f - p) * (1f - p * 0.35f)).coerceIn(0f, 1f)
                        val maxR = 44.dp.toPx() * sizeScale
                        val r = maxR * (0.14f + 0.86f * p)
                        val strokeCore = (3.2f * (1f - p * 0.72f)).dp.toPx() * sizeScale

                        if (glow > 0.02f) {
                            drawCircle(c2.copy(alpha = fade * 0.22f * glow), r, ripple.pos, style = Stroke(strokeCore * 4.2f))
                            drawCircle(c1.copy(alpha = fade * 0.45f * glow), r, ripple.pos, style = Stroke(strokeCore * 2.1f))
                        }
                        drawCircle(c1.copy(alpha = fade * 0.85f), r, ripple.pos, style = Stroke(strokeCore * 1.25f))
                        drawCircle(Color.White.copy(alpha = fade * 0.95f), r, ripple.pos, style = Stroke(strokeCore * 0.65f))

                        if (isCrystal) {
                            drawCrystalShard(triPath, ripple.pos, -38.0 + 42.0 * p, maxR * (0.55f + 0.62f * p), 6.2.dp.toPx() * sizeScale * (1f - p * 0.32f), 25f + 130f * p, c1, fade, glow)
                            drawCrystalShard(triPath, ripple.pos, 155.0 - 32.0 * p, maxR * (0.28f + 0.52f * p), 5.0.dp.toPx() * sizeScale * (1f - p * 0.32f), -40f - 110f * p, c2, fade, glow)
                            drawCrystalShard(triPath, ripple.pos, 58.0 + 28.0 * p, maxR * (0.30f + 0.56f * p), 4.6.dp.toPx() * sizeScale * (1f - p * 0.32f), 80f + 95f * p, c1, fade, glow)
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawCrystalShard(
    path: Path, origin: Offset, angleDeg: Double, dist: Float,
    triR: Float, spinDeg: Float, tint: Color, fade: Float, glow: Float
) {
    val rad = Math.toRadians(angleDeg)
    val cx = origin.x + (cos(rad) * dist).toFloat()
    val cy = origin.y + (sin(rad) * dist).toFloat()
    val center = Offset(cx, cy)

    fun buildTri(scale: Float) {
        path.reset()
        val rr = triR * scale
        for (k in 0 until 3) {
            val a = Math.toRadians(k * 120.0 - 90.0)
            val vx = cx + (cos(a) * rr).toFloat()
            val vy = cy + (sin(a) * rr).toFloat()
            if (k == 0) path.moveTo(vx, vy) else path.lineTo(vx, vy)
        }
        path.close()
    }

    rotate(degrees = spinDeg, pivot = center) {
        if (glow > 0.02f) {
            buildTri(1.48f)
            drawPath(path, tint.copy(alpha = fade * 0.34f * glow))
        }
        buildTri(1.0f)
        drawPath(path, tint.copy(alpha = fade * 0.84f))
        drawPath(path, Color.White.copy(alpha = fade * 0.92f), style = Stroke(1.dp.toPx()))
    }
}
