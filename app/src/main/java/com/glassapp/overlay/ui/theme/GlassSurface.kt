package com.glassapp.overlay.ui.theme

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal data class SparkleParticle(
    val startX: Float,
    val startY: Float,
    val vx: Float,
    val vy: Float,
    val maxRadius: Float,
    val isStar: Boolean,
    val createdMs: Long,
    val durationMs: Long,
    val color: Color
)

@Stable
class LiquidParticleState {
    internal val particles = mutableStateListOf<SparkleParticle>()
    internal var frameTimeMs by mutableLongStateOf(0L)
    private var lastTrailEmitMs = 0L

    fun emitBurst(origin: Offset, count: Int = 7) {
        val now = System.currentTimeMillis()
        if (particles.size > 42) {
            particles.removeRange(0, particles.size - 32)
        }
        val palette = listOf(CrystalWhite, CrystalAquaGlow, GlacierCyan)
        repeat(count) { idx ->
            val angle = (idx * (360f / count) + Random.nextFloat() * 32f) * (Math.PI / 180.0)
            val speed = 0.06f + Random.nextFloat() * 0.14f
            particles += SparkleParticle(
                startX = origin.x + (Random.nextFloat() - 0.5f) * 10f,
                startY = origin.y + (Random.nextFloat() - 0.5f) * 10f,
                vx = (cos(angle) * speed).toFloat(),
                vy = (sin(angle) * speed).toFloat() - 0.03f,
                maxRadius = if (idx % 2 == 0) 6.5f + Random.nextFloat() * 4.5f else 3.5f + Random.nextFloat() * 3.5f,
                isStar = idx % 2 == 0,
                createdMs = now,
                durationMs = 420L + Random.nextLong(220L),
                color = palette[idx % palette.size]
            )
        }
        frameTimeMs = now
    }

    fun emitTrail(origin: Offset) {
        val now = System.currentTimeMillis()
        if (now - lastTrailEmitMs < 48L) return
        lastTrailEmitMs = now
        if (particles.size > 42) {
            particles.removeRange(0, particles.size - 32)
        }
        val angle = Random.nextFloat() * (Math.PI * 2.0)
        val speed = 0.035f + Random.nextFloat() * 0.065f
        particles += SparkleParticle(
            startX = origin.x + (Random.nextFloat() - 0.5f) * 8f,
            startY = origin.y + (Random.nextFloat() - 0.5f) * 8f,
            vx = (cos(angle) * speed).toFloat(),
            vy = (sin(angle) * speed).toFloat() - 0.025f,
            maxRadius = 4.5f + Random.nextFloat() * 4.5f,
            isStar = Random.nextBoolean(),
            createdMs = now,
            durationMs = 380L + Random.nextLong(160L),
            color = if (Random.nextBoolean()) CrystalWhite else CrystalAquaGlow
        )
        frameTimeMs = now
    }
}

@Composable
fun rememberLiquidParticleState(reduceAnimations: Boolean): LiquidParticleState {
    val state = remember { LiquidParticleState() }
    LaunchedEffect(state.particles.size, reduceAnimations) {
        if (reduceAnimations) {
            state.particles.clear()
            return@LaunchedEffect
        }
        while (state.particles.isNotEmpty()) {
            withFrameMillis {
                val now = System.currentTimeMillis()
                state.frameTimeMs = now
                state.particles.removeAll { now - it.createdMs >= it.durationMs }
            }
        }
    }
    return state
}

private fun DrawScope.drawStarSparkle(center: Offset, radius: Float, color: Color, alpha: Float) {
    val inner = radius * 0.34f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + radius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - radius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color.copy(alpha = alpha))
    drawCircle(color = CrystalWhite.copy(alpha = alpha * 0.85f), radius = radius * 0.24f, center = center)
}

fun DrawScope.drawLiquidParticles(state: LiquidParticleState) {
    val now = state.frameTimeMs
    state.particles.forEach { p ->
        val elapsed = (now - p.createdMs).coerceAtLeast(0L).toFloat()
        val progress = (elapsed / p.durationMs.toFloat()).coerceIn(0f, 1f)
        if (progress < 1f) {
            val ease = 1f - (1f - progress) * (1f - progress)
            val cx = p.startX + p.vx * elapsed
            val cy = p.startY + p.vy * elapsed
            val scale = if (progress < 0.28f) progress / 0.28f else 1f - ((progress - 0.28f) / 0.72f) * 0.45f
            val alpha = ((1f - ease) * 0.92f).coerceIn(0f, 1f)
            val radius = (p.maxRadius * scale).coerceAtLeast(0.8f)
            if (p.isStar) {
                drawStarSparkle(Offset(cx, cy), radius, p.color, alpha)
            } else {
                drawCircle(
                    color = p.color.copy(alpha = alpha * 0.55f),
                    radius = radius,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = CrystalWhite.copy(alpha = alpha * 0.9f),
                    radius = radius * 0.42f,
                    center = Offset(cx - radius * 0.25f, cy - radius * 0.25f)
                )
            }
        }
    }
}

/**
 * Adds water-droplet & star sparkle particles on tap and drag/swipe over any surface.
 */
@Composable
fun Modifier.liquidGlassTouchParticles(
    reduceAnimations: Boolean = false,
    burstCount: Int = 7
): Modifier {
    val particleState = rememberLiquidParticleState(reduceAnimations)
    return this
        .pointerInput(reduceAnimations) {
            if (reduceAnimations) return@pointerInput
            awaitPointerEventScope {
                var wasPressed = false
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull()
                    if (change != null) {
                        if (change.pressed && !wasPressed) {
                            wasPressed = true
                            particleState.emitBurst(change.position, count = burstCount)
                        } else if (change.pressed) {
                            particleState.emitTrail(change.position)
                        } else {
                            wasPressed = false
                        }
                    }
                }
            }
        }
        .drawWithContent {
            drawContent()
            if (!reduceAnimations && particleState.particles.isNotEmpty()) {
                drawLiquidParticles(particleState)
            }
        }
}

/**
 * Crystal Daylight Clear Liquid Glass surface:
 * - Clear water-like translucent layers keeping underlying wallpaper/apps readable
 * - Specular Fresnel rim highlight, diagonal water refraction sheen, and caustic edge glow
 * - Emits water-droplet & star sparkle particles on touch/drag unless reduceAnimations is active
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    glassOpacity: Float = 0.38f,
    tintColor: Color = CrystalIceTint,
    rimWidth: Dp = 1.25.dp,
    elevation: Dp = 10.dp,
    highlightBias: Offset = Offset(0f, 0f),
    reduceAnimations: Boolean = false,
    enableTouchParticles: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val safeOpacity = glassOpacity.coerceIn(0.14f, 0.86f)
    val fillBrush = remember(safeOpacity, tintColor) {
        Brush.linearGradient(
            colors = listOf(
                CrystalWhite.copy(alpha = (safeOpacity + 0.16f).coerceAtMost(0.90f)),
                tintColor.copy(alpha = safeOpacity * 0.58f),
                CrystalAquaGlow.copy(alpha = safeOpacity * 0.28f),
                CrystalWhite.copy(alpha = safeOpacity * 0.46f)
            )
        )
    }

    val fresnelBorderBrush = remember(highlightBias) {
        Brush.linearGradient(
            colors = listOf(
                CrystalWhite.copy(alpha = 0.96f),
                CrystalAquaGlow.copy(alpha = 0.65f),
                CrystalWhite.copy(alpha = 0.82f)
            ),
            start = Offset(highlightBias.x, highlightBias.y),
            end = Offset(480f + highlightBias.x, 480f + highlightBias.y)
        )
    }

    val particleModifier = if (enableTouchParticles && !reduceAnimations) {
        Modifier.liquidGlassTouchParticles(reduceAnimations = false, burstCount = 6)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = GlassShadowTint,
                spotColor = GlassShadowTint
            )
            .clip(shape)
            .background(fillBrush)
            .drawBehind {
                // Clear water top surface reflection sheen
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            CrystalWhite.copy(alpha = 0.52f),
                            CrystalWhite.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.45f
                    )
                )
                // Diagonal liquid glass refraction band
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            CrystalWhite.copy(alpha = 0.16f),
                            CrystalAquaGlow.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    )
                )
                // Soft bottom water caustic refraction rim
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            CrystalAquaGlow.copy(alpha = 0.18f)
                        ),
                        startY = size.height * 0.68f,
                        endY = size.height
                    )
                )
            }
            .then(particleModifier)
            .border(width = rimWidth, brush = fresnelBorderBrush, shape = shape)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Tactile pill/capsule button with press-compression, spring rebound, specular shift,
 * fast-decaying radial touch light ripple, and star/water sparkle particles.
 */
@Composable
fun LiquidGlassCapsule(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    reduceAnimations: Boolean = false,
    glassOpacity: Float = 0.46f,
    tintColor: Color = CrystalIceTint,
    shape: Shape = CircleShape,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = if (reduceAnimations) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "capsule_press_scale"
    )

    var touchPoint by remember { mutableStateOf(Offset.Zero) }
    val rippleProgress = remember { Animatable(0f) }
    val particleState = rememberLiquidParticleState(reduceAnimations)
    val scope = rememberCoroutineScope()

    LaunchedEffect(isPressed) {
        if (isPressed && !reduceAnimations) {
            scope.launch {
                rippleProgress.snapTo(0f)
                rippleProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    LiquidGlassSurface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(reduceAnimations) {
                awaitPointerEventScope {
                    var wasPressed = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull()
                        if (change != null) {
                            if (change.pressed) {
                                touchPoint = change.position
                                if (!reduceAnimations) {
                                    if (!wasPressed) {
                                        wasPressed = true
                                        particleState.emitBurst(change.position, count = 8)
                                    } else {
                                        particleState.emitTrail(change.position)
                                    }
                                }
                            } else {
                                wasPressed = false
                            }
                        }
                    }
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = GlacierCyan),
                onClick = onClick
            ),
        shape = shape,
        glassOpacity = glassOpacity,
        tintColor = tintColor,
        elevation = if (isPressed) 4.dp else 8.dp,
        highlightBias = if (isPressed) Offset(44f, 32f) else Offset.Zero,
        reduceAnimations = reduceAnimations,
        enableTouchParticles = false,
        contentPadding = contentPadding
    ) {
        Box(
            modifier = Modifier.drawBehind {
                if (!reduceAnimations && rippleProgress.value > 0f && rippleProgress.value < 1f) {
                    val maxRadius = size.maxDimension * 0.90f
                    val radius = maxRadius * rippleProgress.value
                    val alpha = (1f - rippleProgress.value) * 0.38f
                    val center = if (touchPoint == Offset.Zero) center else touchPoint
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                CrystalWhite.copy(alpha = alpha),
                                CrystalAquaGlow.copy(alpha = alpha * 0.55f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = radius.coerceAtLeast(1f)
                        ),
                        radius = radius,
                        center = center
                    )
                }
                if (!reduceAnimations && particleState.particles.isNotEmpty()) {
                    drawLiquidParticles(particleState)
                }
            },
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

fun supportsHardwareWindowBlur(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
