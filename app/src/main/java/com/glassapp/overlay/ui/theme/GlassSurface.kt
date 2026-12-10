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
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.drawscope.Stroke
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

internal data class LiquidRippleRing(
    val centerX: Float,
    val centerY: Float,
    val maxRadius: Float,
    val createdMs: Long,
    val durationMs: Long,
    val color: Color
)

@Stable
class LiquidParticleState {
    internal val particles = mutableStateListOf<SparkleParticle>()
    internal val ripples = mutableStateListOf<LiquidRippleRing>()
    internal var frameTimeMs by mutableLongStateOf(0L)
    private var lastTrailEmitMs = 0L

    val hasActiveEffects: Boolean
        get() = particles.isNotEmpty() || ripples.isNotEmpty()

    fun emitBurst(origin: Offset, count: Int = 9, ringRadius: Float = 72f) {
        val now = System.currentTimeMillis()
        if (particles.size > 56) {
            particles.removeRange(0, particles.size - 40)
        }
        if (ripples.size > 10) {
            ripples.removeRange(0, ripples.size - 6)
        }
        ripples += LiquidRippleRing(
            centerX = origin.x,
            centerY = origin.y,
            maxRadius = ringRadius,
            createdMs = now,
            durationMs = 440L,
            color = CrystalAquaGlow
        )
        val palette = listOf(CrystalWhite, CrystalAquaGlow, GlacierCyan)
        repeat(count) { idx ->
            val angle = (idx * (360f / count) + Random.nextFloat() * 34f) * (Math.PI / 180.0)
            val speed = 0.055f + Random.nextFloat() * 0.145f
            val isStar = idx % 2 == 0
            particles += SparkleParticle(
                startX = origin.x + (Random.nextFloat() - 0.5f) * 12f,
                startY = origin.y + (Random.nextFloat() - 0.5f) * 12f,
                vx = (cos(angle) * speed).toFloat(),
                vy = (sin(angle) * speed).toFloat() - 0.045f,
                maxRadius = if (isStar) 6.5f + Random.nextFloat() * 5.5f else 5.0f + Random.nextFloat() * 6.0f,
                isStar = isStar,
                createdMs = now,
                durationMs = 460L + Random.nextLong(260L),
                color = palette[idx % palette.size]
            )
        }
        frameTimeMs = now
    }

    fun emitTrail(origin: Offset) {
        val now = System.currentTimeMillis()
        if (now - lastTrailEmitMs < 42L) return
        lastTrailEmitMs = now
        if (particles.size > 56) {
            particles.removeRange(0, particles.size - 40)
        }
        val angle = Random.nextFloat() * (Math.PI * 2.0)
        val speed = 0.03f + Random.nextFloat() * 0.07f
        val isStar = Random.nextInt(3) == 0
        particles += SparkleParticle(
            startX = origin.x + (Random.nextFloat() - 0.5f) * 10f,
            startY = origin.y + (Random.nextFloat() - 0.5f) * 10f,
            vx = (cos(angle) * speed).toFloat(),
            vy = (sin(angle) * speed).toFloat() - 0.04f,
            maxRadius = if (isStar) 5.5f + Random.nextFloat() * 4.5f else 4.5f + Random.nextFloat() * 5.0f,
            isStar = isStar,
            createdMs = now,
            durationMs = 420L + Random.nextLong(200L),
            color = if (Random.nextBoolean()) CrystalWhite else CrystalAquaGlow
        )
        frameTimeMs = now
    }
}

@Composable
fun rememberLiquidParticleState(reduceAnimations: Boolean): LiquidParticleState {
    val state = remember { LiquidParticleState() }
    LaunchedEffect(state.particles.size, state.ripples.size, reduceAnimations) {
        if (reduceAnimations) {
            state.particles.clear()
            state.ripples.clear()
            return@LaunchedEffect
        }
        while (state.hasActiveEffects) {
            withFrameMillis {
                val now = System.currentTimeMillis()
                state.frameTimeMs = now
                state.particles.removeAll { now - it.createdMs >= it.durationMs }
                state.ripples.removeAll { now - it.createdMs >= it.durationMs }
            }
        }
    }
    return state
}

private fun DrawScope.drawStarSparkle(center: Offset, radius: Float, color: Color, alpha: Float) {
    // Soft luminous halo behind star
    drawCircle(
        color = CrystalAquaGlow.copy(alpha = alpha * 0.28f),
        radius = radius * 1.15f,
        center = center
    )
    val inner = radius * 0.30f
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
    drawCircle(color = CrystalWhite.copy(alpha = alpha * 0.95f), radius = radius * 0.24f, center = center)
}

private fun DrawScope.drawLiquidBubble(center: Offset, radius: Float, color: Color, alpha: Float) {
    // Ultra-clear crystal bubble interior
    drawCircle(
        color = color.copy(alpha = alpha * 0.16f),
        radius = radius,
        center = center
    )
    // Prismatic chromatic bubble rim
    drawCircle(
        brush = Brush.sweepGradient(
            colors = listOf(
                CrystalWhite.copy(alpha = alpha * 0.92f),
                PrismCyan.copy(alpha = alpha * 0.72f),
                PrismViolet.copy(alpha = alpha * 0.65f),
                PrismRed.copy(alpha = alpha * 0.68f),
                PrismAmber.copy(alpha = alpha * 0.72f),
                CrystalWhite.copy(alpha = alpha * 0.92f)
            ),
            center = center
        ),
        radius = radius,
        center = center,
        style = Stroke(width = (radius * 0.24f).coerceIn(1.1f, 2.4f))
    )
    // Specular glossy highlight dot inside top-left of bubble
    drawCircle(
        color = CrystalWhite.copy(alpha = alpha * 0.96f),
        radius = (radius * 0.28f).coerceAtLeast(0.8f),
        center = Offset(center.x - radius * 0.32f, center.y - radius * 0.32f)
    )
}

fun DrawScope.drawLiquidParticles(state: LiquidParticleState) {
    val now = state.frameTimeMs
    state.ripples.forEach { ring ->
        val elapsed = (now - ring.createdMs).coerceAtLeast(0L).toFloat()
        val progress = (elapsed / ring.durationMs.toFloat()).coerceIn(0f, 1f)
        if (progress < 1f) {
            val easeOut = 1f - (1f - progress) * (1f - progress)
            val radius = (ring.maxRadius * easeOut).coerceAtLeast(2f)
            val alpha = ((1f - easeOut) * 0.70f).coerceIn(0f, 1f)
            drawCircle(
                color = ring.color.copy(alpha = alpha * 0.16f),
                radius = radius,
                center = Offset(ring.centerX, ring.centerY)
            )
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        CrystalWhite.copy(alpha = alpha),
                        PrismCyan.copy(alpha = alpha * 0.8f),
                        PrismRed.copy(alpha = alpha * 0.7f),
                        PrismAmber.copy(alpha = alpha * 0.8f),
                        CrystalWhite.copy(alpha = alpha)
                    ),
                    center = Offset(ring.centerX, ring.centerY)
                ),
                radius = radius,
                center = Offset(ring.centerX, ring.centerY),
                style = Stroke(width = (3.4f * (1f - progress)).coerceAtLeast(1.0f))
            )
        }
    }

    state.particles.forEach { p ->
        val elapsed = (now - p.createdMs).coerceAtLeast(0L).toFloat()
        val progress = (elapsed / p.durationMs.toFloat()).coerceIn(0f, 1f)
        if (progress < 1f) {
            val ease = 1f - (1f - progress) * (1f - progress)
            val cx = p.startX + p.vx * elapsed
            val cy = p.startY + p.vy * elapsed - (0.018f * elapsed * progress)
            val scale = if (progress < 0.24f) progress / 0.24f else 1f - ((progress - 0.24f) / 0.76f) * 0.38f
            val alpha = ((1f - ease) * 0.95f).coerceIn(0f, 1f)
            val radius = (p.maxRadius * scale).coerceAtLeast(1.0f)
            if (p.isStar) {
                drawStarSparkle(Offset(cx, cy), radius, p.color, alpha)
            } else {
                drawLiquidBubble(Offset(cx, cy), radius, p.color, alpha)
            }
        }
    }
}

/**
 * Adds Liquid Plus water-bubble, star sparkle, and ripple ring particles on tap and drag/swipe over any surface.
 */
@Composable
fun Modifier.liquidGlassTouchParticles(
    reduceAnimations: Boolean = false,
    burstCount: Int = 9,
    ringRadius: Float = 76f
): Modifier {
    val particleState = rememberLiquidParticleState(reduceAnimations)
    return this
        .pointerInput(reduceAnimations, burstCount, ringRadius) {
            if (reduceAnimations) return@pointerInput
            awaitPointerEventScope {
                var wasPressed = false
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull()
                    if (change != null) {
                        if (change.pressed && !wasPressed) {
                            wasPressed = true
                            particleState.emitBurst(
                                origin = change.position,
                                count = burstCount,
                                ringRadius = ringRadius
                            )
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
            if (!reduceAnimations && particleState.hasActiveEffects) {
                drawLiquidParticles(particleState)
            }
        }
}

/**
 * Adds tactile Liquid Plus press compression + spring rebound + radial water glow + bubbles & stars
 * to any clickable card, app icon tile, or panel row.
 */
@Composable
fun Modifier.liquidGlassPressClickable(
    reduceAnimations: Boolean = false,
    pressedScale: Float = 0.91f,
    burstCount: Int = 10,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = if (reduceAnimations) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "liquid_tile_press_scale"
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
                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(reduceAnimations, burstCount) {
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
                                    particleState.emitBurst(change.position, count = burstCount, ringRadius = 64f)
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
        )
        .drawWithContent {
            drawContent()
            if (!reduceAnimations && rippleProgress.value > 0f && rippleProgress.value < 1f) {
                val maxRadius = size.maxDimension * 0.95f
                val radius = maxRadius * rippleProgress.value
                val alpha = (1f - rippleProgress.value) * 0.36f
                val center = if (touchPoint == Offset.Zero) center else touchPoint
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CrystalWhite.copy(alpha = alpha),
                            PrismCyan.copy(alpha = alpha * 0.48f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius.coerceAtLeast(1f)
                    ),
                    radius = radius,
                    center = center
                )
            }
            if (!reduceAnimations && particleState.hasActiveEffects) {
                drawLiquidParticles(particleState)
            }
        }
}

/**
 * Ultra-clear ("bening") Crystal Liquid Glass surface with:
 * - True see-through optical lens center + subtle curved meniscus shading
 * - Prismatic RGB chromatic aberration rim fringes (red/amber -> cyan/violet) along curved edges
 * - Crisp Fresnel specular highlights & Liquid Plus touch particles
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    glassOpacity: Float = 0.16f,
    tintColor: Color = CrystalIceTint,
    rimWidth: Dp = 1.35.dp,
    elevation: Dp = 10.dp,
    highlightBias: Offset = Offset(0f, 0f),
    reduceAnimations: Boolean = false,
    enableTouchParticles: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val safeOpacity = glassOpacity.coerceIn(0.06f, 0.72f)
    val fillBrush = remember(safeOpacity, tintColor) {
        Brush.verticalGradient(
            colors = listOf(
                CrystalWhite.copy(alpha = (safeOpacity * 0.90f + 0.08f).coerceAtMost(0.68f)),
                tintColor.copy(alpha = safeOpacity * 0.34f),
                CrystalWhite.copy(alpha = safeOpacity * 0.20f),
                CrystalWhite.copy(alpha = (safeOpacity * 0.65f + 0.06f).coerceAtMost(0.56f))
            )
        )
    }

    val fresnelBorderBrush = remember(highlightBias) {
        Brush.linearGradient(
            colors = listOf(
                CrystalWhite.copy(alpha = 0.96f),
                PrismCyan.copy(alpha = 0.62f),
                PrismAmber.copy(alpha = 0.42f),
                PrismRed.copy(alpha = 0.46f),
                CrystalWhite.copy(alpha = 0.88f)
            ),
            start = Offset(highlightBias.x, highlightBias.y),
            end = Offset(520f + highlightBias.x, 420f + highlightBias.y)
        )
    }

    val particleModifier = if (enableTouchParticles && !reduceAnimations) {
        Modifier.liquidGlassTouchParticles(reduceAnimations = false, burstCount = 8)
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
                val edgeBand = size.minDimension.coerceAtLeast(24f) * 0.24f
                // Left chromatic dispersion fringe (Red -> Amber -> Cyan)
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            PrismRed.copy(alpha = 0.24f),
                            PrismAmber.copy(alpha = 0.16f),
                            PrismCyan.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        startX = 0f,
                        endX = edgeBand
                    )
                )
                // Right chromatic dispersion fringe (Violet -> Blue -> Cyan)
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            PrismCyan.copy(alpha = 0.12f),
                            PrismBlue.copy(alpha = 0.18f),
                            PrismViolet.copy(alpha = 0.22f)
                        ),
                        startX = (size.width - edgeBand).coerceAtLeast(0f),
                        endX = size.width
                    )
                )
                // Top optical meniscus specular highlight
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            CrystalWhite.copy(alpha = 0.56f),
                            CrystalWhite.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.28f
                    )
                )
                // Subtle diagonal prism sheen across glass body
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            CrystalWhite.copy(alpha = 0.14f),
                            PrismCyan.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    )
                )
                // Bottom inner meniscus caustic reflection
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            PrismAmber.copy(alpha = 0.08f),
                            CrystalWhite.copy(alpha = 0.26f)
                        ),
                        startY = (size.height * 0.74f).coerceAtLeast(0f),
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
 * fast-decaying radial touch light ripple, and Liquid Plus bubble + star particles.
 */
@Composable
fun LiquidGlassCapsule(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    reduceAnimations: Boolean = false,
    glassOpacity: Float = 0.20f,
    tintColor: Color = CrystalIceTint,
    shape: Shape = CircleShape,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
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
                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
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
                                        particleState.emitBurst(change.position, count = 10, ringRadius = 68f)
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
        elevation = if (isPressed) 4.dp else 10.dp,
        highlightBias = if (isPressed) Offset(48f, 32f) else Offset.Zero,
        reduceAnimations = reduceAnimations,
        enableTouchParticles = false,
        contentPadding = contentPadding
    ) {
        Box(
            modifier = Modifier.drawWithContent {
                drawContent()
                if (!reduceAnimations && rippleProgress.value > 0f && rippleProgress.value < 1f) {
                    val maxRadius = size.maxDimension * 0.95f
                    val radius = maxRadius * rippleProgress.value
                    val alpha = (1f - rippleProgress.value) * 0.42f
                    val center = if (touchPoint == Offset.Zero) center else touchPoint
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                CrystalWhite.copy(alpha = alpha),
                                PrismCyan.copy(alpha = alpha * 0.55f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = radius.coerceAtLeast(1f)
                        ),
                        radius = radius,
                        center = center
                    )
                }
                if (!reduceAnimations && particleState.hasActiveEffects) {
                    drawLiquidParticles(particleState)
                }
            },
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/**
 * Compact circular Liquid Plus icon button with press-squish, spring rebound, bubbles, and stars.
 */
@Composable
fun LiquidGlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 36.dp,
    reduceAnimations: Boolean = false,
    tintColor: Color = CrystalWhite,
    content: @Composable BoxScope.() -> Unit
) {
    LiquidGlassCapsule(
        onClick = onClick,
        modifier = modifier.size(sizeDp),
        reduceAnimations = reduceAnimations,
        glassOpacity = 0.24f,
        tintColor = tintColor,
        shape = CircleShape,
        contentPadding = PaddingValues(0.dp),
        content = content
    )
}

fun supportsHardwareWindowBlur(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

