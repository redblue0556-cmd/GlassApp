package com.glassapp.overlay.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

enum class LiquidDockTab {
    HOME,
    SETTINGS,
    SEARCH,
    FLOATING
}

/**
 * Renders the user's anime crystal wallpaper with orientation-aware BiasAlignment so the character's
 * face, silver hair, and open book remain centered cleanly on horizontal (landscape) and portrait screens.
 */
@Composable
fun AnimeCrystalBackdrop(
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isHorizontal = maxWidth >= maxHeight
        val alignment = remember(isHorizontal) {
            if (isHorizontal) {
                // Horizontal/landscape: centers the anime character (face + hair + book) right in the middle
                // while keeping top ahoge unclipped and trimming the bottom edge cleanly.
                BiasAlignment(horizontalBias = -0.05f, verticalBias = -0.34f)
            } else {
                // Portrait/vertical: shifts horizontally toward the anime character so she stays dead-center.
                BiasAlignment(horizontalBias = -0.14f, verticalBias = 0f)
            }
        }

        Image(
            painter = painterResource(id = R.drawable.bg_anime_glass),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = alignment,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle atmospheric readability mist at top/bottom edges only; center stays 100% pure & transparent
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x4A0C1826),
                        0.26f to Color(0x160C1826),
                        0.58f to Color.Transparent,
                        0.84f to Color(0x280C1826),
                        1.0f to Color(0x520C1826)
                    )
                )
        )
    }
}

/**
 * Computes an analytical 2D smooth metaball liquid neck bridge connecting circle 1 and circle 2.
 * Returns null when circles are too far apart or completely concentric.
 */
fun buildMetaballBridgePath(
    center1: Offset,
    radius1: Float,
    center2: Offset,
    radius2: Float,
    maxSpreadPx: Float,
    handleRate: Float = 2.35f,
    v: Float = 0.5f
): Path? {
    val dx = center2.x - center1.x
    val dy = center2.y - center1.y
    val d = hypot(dx, dy)
    val maxDist = radius1 + radius2 + maxSpreadPx
    if (d <= 1e-3f || d >= maxDist || d <= kotlin.math.abs(radius1 - radius2)) {
        return null
    }

    val angleBetween = atan2(dy, dx).toDouble()
    val u1: Double
    val u2: Double
    if (d < radius1 + radius2) {
        val c1 = ((radius1 * radius1 + d * d - radius2 * radius2) / (2.0 * radius1 * d)).coerceIn(-1.0, 1.0)
        val c2 = ((radius2 * radius2 + d * d - radius1 * radius1) / (2.0 * radius2 * d)).coerceIn(-1.0, 1.0)
        u1 = acos(c1)
        u2 = acos(c2)
    } else {
        u1 = 0.0
        u2 = 0.0
    }

    val maxSpread = acos(((radius1 - radius2) / d).toDouble().coerceIn(-1.0, 1.0))
    val angle1a = angleBetween + u1 + (maxSpread - u1) * v
    val angle1b = angleBetween - u1 - (maxSpread - u1) * v
    val angle2a = angleBetween + PI - u2 - (PI - u2 - maxSpread) * v
    val angle2b = angleBetween - PI + u2 + (PI - u2 - maxSpread) * v

    val p1a = Offset(
        center1.x + (cos(angle1a) * radius1).toFloat(),
        center1.y + (sin(angle1a) * radius1).toFloat()
    )
    val p1b = Offset(
        center1.x + (cos(angle1b) * radius1).toFloat(),
        center1.y + (sin(angle1b) * radius1).toFloat()
    )
    val p2a = Offset(
        center2.x + (cos(angle2a) * radius2).toFloat(),
        center2.y + (sin(angle2a) * radius2).toFloat()
    )
    val p2b = Offset(
        center2.x + (cos(angle2b) * radius2).toFloat(),
        center2.y + (sin(angle2b) * radius2).toFloat()
    )

    val totalRadius = radius1 + radius2
    val d2Base = min(v * handleRate, hypot(p1a.x - p2a.x, p1a.y - p2a.y) / totalRadius)
    val d2 = d2Base * min(1f, (d * 2f) / totalRadius)
    val handleLen1 = radius1 * d2
    val handleLen2 = radius2 * d2

    val h1a = Offset(
        p1a.x + (cos(angle1a - PI / 2.0) * handleLen1).toFloat(),
        p1a.y + (sin(angle1a - PI / 2.0) * handleLen1).toFloat()
    )
    val h2a = Offset(
        p2a.x + (cos(angle2a + PI / 2.0) * handleLen2).toFloat(),
        p2a.y + (sin(angle2a + PI / 2.0) * handleLen2).toFloat()
    )
    val h2b = Offset(
        p2b.x + (cos(angle2b - PI / 2.0) * handleLen2).toFloat(),
        p2b.y + (sin(angle2b - PI / 2.0) * handleLen2).toFloat()
    )
    val h1b = Offset(
        p1b.x + (cos(angle1b + PI / 2.0) * handleLen1).toFloat(),
        p1b.y + (sin(angle1b + PI / 2.0) * handleLen1).toFloat()
    )

    return Path().apply {
        moveTo(p1a.x, p1a.y)
        cubicTo(h1a.x, h1a.y, h2a.x, h2a.y, p2a.x, p2a.y)
        lineTo(p2b.x, p2b.y)
        cubicTo(h2b.x, h2b.y, h1b.x, h1b.y, p1b.x, p1b.y)
        close()
    }
}

/**
 * Draws an ultra-clear optical liquid glass shape with multi-channel chromatic RGB dispersion fringes
 * along curved edges and crisp specular meniscus highlights.
 */
fun DrawScope.drawPrismaticCrystalPath(
    path: Path,
    boundsCenter: Offset,
    boundsRadius: Float,
    opacityScale: Float = 0.18f
) {
    val safeAlpha = opacityScale.coerceIn(0.06f, 0.50f)
    // Soft ambient drop-glow beneath clear lens
    drawPath(
        path = path,
        color = GlassShadowTint.copy(alpha = 0.22f),
        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
    )

    clipPath(path) {
        // Ultra-clear glass optical body
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    CrystalWhite.copy(alpha = (safeAlpha + 0.14f).coerceAtMost(0.45f)),
                    CrystalIceTint.copy(alpha = safeAlpha * 0.28f),
                    CrystalWhite.copy(alpha = safeAlpha * 0.14f),
                    CrystalWhite.copy(alpha = (safeAlpha + 0.08f).coerceAtMost(0.36f))
                )
            )
        )
        // Left-side warm chromatic dispersion (Red -> Amber)
        drawPath(
            path = path,
            color = PrismRed.copy(alpha = 0.40f),
            style = Stroke(width = 7.dp.toPx())
        )
        drawPath(
            path = path,
            color = PrismAmber.copy(alpha = 0.34f),
            style = Stroke(width = 4.5.dp.toPx())
        )
        // Right/curved-edge cool chromatic dispersion (Cyan -> Violet)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    PrismCyan.copy(alpha = 0.24f),
                    PrismViolet.copy(alpha = 0.26f)
                ),
                center = boundsCenter,
                radius = boundsRadius.coerceAtLeast(32f)
            ),
            radius = boundsRadius.coerceAtLeast(32f),
            center = boundsCenter
        )
        // Specular white top meniscus sheen
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(
                    CrystalWhite.copy(alpha = 0.88f),
                    CrystalWhite.copy(alpha = 0.12f),
                    CrystalWhite.copy(alpha = 0.42f)
                )
            ),
            style = Stroke(width = 2.6.dp.toPx())
        )
    }

    // Outer razor-crisp chromatic Fresnel rim
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(
                CrystalWhite.copy(alpha = 0.96f),
                PrismCyan.copy(alpha = 0.70f),
                PrismAmber.copy(alpha = 0.48f),
                PrismRed.copy(alpha = 0.52f),
                CrystalWhite.copy(alpha = 0.92f)
            )
        ),
        style = Stroke(width = 1.4.dp.toPx())
    )
}

/**
 * Interactive Gooey Liquid Glass Pill Bar matching the reference video:
 * - Ultra-clear capsule housing 4 action orbs (Home, Apps/Settings, draggable Search, Floating Mode)
 * - Selecting tabs slides a luminous crystal lens droplet horizontally across the pill
 * - Dragging the Search orb pulls a clear rainbow-refracting liquid droplet out of the bar with an
 *   elastic concave metaball liquid neck, pinches into a detached lens bubble, and springs back on release!
 */
@Composable
fun LiquidMetaballDockBar(
    selectedTab: LiquidDockTab,
    serviceRunning: Boolean,
    reduceAnimations: Boolean,
    glassOpacity: Float,
    onSelectHome: () -> Unit,
    onToggleSettings: () -> Unit,
    onFocusSearch: () -> Unit,
    onToggleFloatingService: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val particleState = rememberLiquidParticleState(reduceAnimations)

    val draggedOffset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var isDraggingOrb by remember { mutableStateOf(false) }

    val activeIndexTarget = when (selectedTab) {
        LiquidDockTab.HOME -> 0f
        LiquidDockTab.SETTINGS -> 1f
        LiquidDockTab.SEARCH -> 2f
        LiquidDockTab.FLOATING -> 3f
    }
    val activeSlot by animateFloatAsState(
        targetValue = activeIndexTarget,
        animationSpec = if (reduceAnimations) snap() else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "metaball_active_slot"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        val barWidthDp = min(maxWidth.value, 360f).dp
        val barHeightDp = 64.dp
        val barWidthPx = with(density) { barWidthDp.toPx() }
        val barHeightPx = with(density) { barHeightDp.toPx() }
        val pillCornerPx = barHeightPx / 2f
        val orbRadiusPx = with(density) { 27.dp.toPx() }
        val maxPullBridgePx = with(density) { 54.dp.toPx() }

        // 4 evenly spaced slot centers along the capsule
        val slotCentersX = remember(barWidthPx) {
            List(4) { idx -> barWidthPx * (0.145f + idx * 0.2367f) }
        }
        val activeOrbCenterX = run {
            val clamped = activeSlot.coerceIn(0f, 3f)
            val low = clamped.toInt().coerceIn(0, 2)
            val frac = clamped - low
            slotCentersX[low] + (slotCentersX[low + 1] - slotCentersX[low]) * frac
        }
        val barCenterY = barHeightPx / 2f
        val searchAnchor = Offset(slotCentersX[2], barCenterY)
        val pulledCenter = searchAnchor + draggedOffset.value

        Box(
            modifier = Modifier
                .widthIn(max = barWidthDp)
                .fillMaxWidth()
                .height(barHeightDp),
            contentAlignment = Alignment.Center
        ) {
            // Render unified crystal glass capsule + liquid metaball neck + detached lens droplet
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { clip = false }
            ) {
                val barRect = RoundRect(
                    rect = Rect(0f, 0f, size.width, size.height),
                    cornerRadius = CornerRadius(pillCornerPx, pillCornerPx)
                )
                val barPath = Path().apply { addRoundRect(barRect) }

                // Base clear prismatic glass bar
                drawPrismaticCrystalPath(
                    path = barPath,
                    boundsCenter = Offset(size.width / 2f, size.height / 2f),
                    boundsRadius = max(size.width, size.height) * 0.65f,
                    opacityScale = glassOpacity
                )

                // Sliding active-tab liquid lens highlight inside the bar
                val lensCenter = Offset(activeOrbCenterX, barCenterY)
                val lensPath = Path().apply {
                    addOval(
                        Rect(
                            center = lensCenter,
                            radius = orbRadiusPx * 0.92f
                        )
                    )
                }
                drawPrismaticCrystalPath(
                    path = lensPath,
                    boundsCenter = lensCenter,
                    boundsRadius = orbRadiusPx,
                    opacityScale = glassOpacity + 0.08f
                )

                // If Search orb is being pulled or snapping back, draw gooey metaball bridge + pulled droplet!
                val pullDist = hypot(draggedOffset.value.x, draggedOffset.value.y)
                if (pullDist > 2f) {
                    val anchorRadius = orbRadiusPx * 0.86f
                    val dropletRadius = orbRadiusPx * 1.04f

                    // Anchor bulge on capsule edge toward the pulled droplet
                    val angle = atan2(draggedOffset.value.y, draggedOffset.value.x)
                    val anchorCenter = Offset(
                        x = searchAnchor.x + cos(angle) * min(pullDist * 0.22f, pillCornerPx * 0.42f),
                        y = searchAnchor.y + sin(angle) * min(pullDist * 0.22f, pillCornerPx * 0.42f)
                    )

                    val bridge = buildMetaballBridgePath(
                        center1 = anchorCenter,
                        radius1 = anchorRadius,
                        center2 = pulledCenter,
                        radius2 = dropletRadius,
                        maxSpreadPx = maxPullBridgePx
                    )
                    if (bridge != null) {
                        val combined = Path.combine(
                            androidx.compose.ui.graphics.PathOperation.Union,
                            bridge,
                            Path().apply {
                                addOval(Rect(center = pulledCenter, radius = dropletRadius))
                            }
                        )
                        drawPrismaticCrystalPath(
                            path = combined,
                            boundsCenter = pulledCenter,
                            boundsRadius = dropletRadius * 1.4f,
                            opacityScale = glassOpacity + 0.10f
                        )
                    } else {
                        // Cleanly pinched-off floating rainbow droplet orb!
                        val orbPath = Path().apply {
                            addOval(Rect(center = pulledCenter, radius = dropletRadius))
                        }
                        drawPrismaticCrystalPath(
                            path = orbPath,
                            boundsCenter = pulledCenter,
                            boundsRadius = dropletRadius * 1.3f,
                            opacityScale = glassOpacity + 0.12f
                        )
                    }
                }

                if (!reduceAnimations && particleState.hasActiveEffects) {
                    drawLiquidParticles(particleState)
                }
            }

            // Interactive 4 icon slots on top of the crystal capsule
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockActionIcon(
                    selected = selectedTab == LiquidDockTab.HOME,
                    reduceAnimations = reduceAnimations,
                    testTag = "dock_tab_home",
                    onClick = {
                        particleState.emitBurst(Offset(slotCentersX[0], barCenterY), count = 10)
                        onSelectHome()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Home,
                        contentDescription = "Beranda",
                        tint = if (selectedTab == LiquidDockTab.HOME) PrismCyan else CrystalWhite,
                        modifier = Modifier.size(22.dp)
                    )
                }

                DockActionIcon(
                    selected = selectedTab == LiquidDockTab.SETTINGS,
                    reduceAnimations = reduceAnimations,
                    testTag = "dock_tab_settings",
                    onClick = {
                        particleState.emitBurst(Offset(slotCentersX[1], barCenterY), count = 10)
                        onToggleSettings()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.GridView,
                        contentDescription = "Pengaturan & Mini-App",
                        tint = if (selectedTab == LiquidDockTab.SETTINGS) PrismCyan else CrystalWhite,
                        modifier = Modifier.size(21.dp)
                    )
                }

                // Draggable Gooey Search Orb!
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = draggedOffset.value.x.roundToInt(),
                                y = draggedOffset.value.y.roundToInt()
                            )
                        }
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .testTag("dock_tab_search")
                        .pointerInput(reduceAnimations) {
                            detectDragGestures(
                                onDragStart = {
                                    isDraggingOrb = true
                                    if (!reduceAnimations) {
                                        particleState.emitBurst(searchAnchor, count = 8, ringRadius = 64f)
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val next = Offset(
                                        x = (draggedOffset.value.x + dragAmount.x).coerceIn(-160f, 160f),
                                        y = (draggedOffset.value.y + dragAmount.y).coerceIn(-210f, 95f)
                                    )
                                    scope.launch { draggedOffset.snapTo(next) }
                                    if (!reduceAnimations) {
                                        particleState.emitTrail(searchAnchor + next)
                                    }
                                },
                                onDragEnd = {
                                    isDraggingOrb = false
                                    if (!reduceAnimations) {
                                        particleState.emitBurst(searchAnchor + draggedOffset.value, count = 12)
                                    }
                                    scope.launch {
                                        draggedOffset.animateTo(
                                            targetValue = Offset.Zero,
                                            animationSpec = if (reduceAnimations) {
                                                snap()
                                            } else {
                                                spring(
                                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                                    stiffness = Spring.StiffnessMediumLow
                                                )
                                            }
                                        )
                                    }
                                    onFocusSearch()
                                },
                                onDragCancel = {
                                    isDraggingOrb = false
                                    scope.launch { draggedOffset.animateTo(Offset.Zero) }
                                }
                            )
                        }
                        .liquidGlassPressClickable(
                            reduceAnimations = reduceAnimations,
                            pressedScale = 0.88f,
                            burstCount = 10,
                            onClick = {
                                if (!isDraggingOrb) {
                                    particleState.emitBurst(Offset(slotCentersX[2], barCenterY), count = 10)
                                    onFocusSearch()
                                }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Cari aplikasi (geser untuk tarik gelembung)",
                        tint = if (selectedTab == LiquidDockTab.SEARCH || isDraggingOrb) PrismCyan else CrystalWhite,
                        modifier = Modifier.size(22.dp)
                    )
                }

                DockActionIcon(
                    selected = serviceRunning || selectedTab == LiquidDockTab.FLOATING,
                    reduceAnimations = reduceAnimations,
                    testTag = "dock_tab_floating",
                    onClick = {
                        particleState.emitBurst(Offset(slotCentersX[3], barCenterY), count = 12)
                        onToggleFloatingService()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Sensors,
                        contentDescription = "Mode Mengambang",
                        tint = if (serviceRunning) PrismCyan else CrystalWhite,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DockActionIcon(
    selected: Boolean,
    reduceAnimations: Boolean,
    testTag: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .testTag(testTag)
            .liquidGlassPressClickable(
                reduceAnimations = reduceAnimations,
                pressedScale = 0.88f,
                burstCount = 10,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        LaunchedEffect(selected) { }
        content()
    }
}
