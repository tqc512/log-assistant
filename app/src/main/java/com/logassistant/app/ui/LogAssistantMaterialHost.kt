package com.logassistant.app.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.background
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.toPath
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.ViewCompat
import android.view.View
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import kotlinx.coroutines.launch

private val LogAssistantColors = lightColorScheme(
    primary = Color(0xFF2457D6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFBCC9FF),
    onPrimaryContainer = Color(0xFF001A41),
    secondary = Color(0xFF006B5B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF72F8DB),
    onSecondaryContainer = Color(0xFF00201A),
    background = Color(0xFFF7F9FF),
    onBackground = Color(0xFF1A1B20),
    surface = Color(0xFFF7F9FF),
    onSurface = Color(0xFF1A1B20),
    surfaceVariant = Color(0xFFE2E6F0),
    onSurfaceVariant = Color(0xFF45464F),
    outline = Color(0xFF757780)
)

private val LogAssistantDarkColors = darkColorScheme(
    primary = Color(0xFFB9C5FF),
    onPrimary = Color(0xFF0A2E78),
    primaryContainer = Color(0xFF29458F),
    onPrimaryContainer = Color(0xFFDCE2FF),
    secondary = Color(0xFF55DBC1),
    onSecondary = Color(0xFF00382F),
    secondaryContainer = Color(0xFF005044),
    onSecondaryContainer = Color(0xFF72F8DB),
    background = Color(0xFF111318),
    onBackground = Color(0xFFE2E2E9),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE2E2E9),
    surfaceVariant = Color(0xFF45464F),
    onSurfaceVariant = Color(0xFFC5C6D0),
    outline = Color(0xFF8F909A)
)

private data class MaterialMode(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val shapeCycle: List<RoundedPolygon>,
    val initialShapeIndex: Int,
    val indicatorWidth: Dp,
    val indicatorHeight: Dp
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LogAssistantMaterialHost(
    contentView: View,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    var activeIndex by remember { mutableIntStateOf(selectedIndex.coerceIn(0, 2)) }
    val modes = remember {
        val cycle = listOf(
            MaterialShapes.Circle,
            MaterialShapes.Cookie6Sided,
            MaterialShapes.Pentagon,
            MaterialShapes.Sunny
        )
        listOf(
            MaterialMode("过去", Icons.Default.History, cycle, 1, 72.dp, 60.dp),
            MaterialMode("未来", Icons.Default.Schedule, cycle, 2, 72.dp, 60.dp),
            MaterialMode("现在", Icons.Default.Bolt, cycle, 3, 72.dp, 60.dp)
        )
    }

    val colors = if (isSystemInDarkTheme()) LogAssistantDarkColors else LogAssistantColors
    MaterialTheme(
        colorScheme = colors,
        shapes = Shapes(
            extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(4.dp),
            small = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
            medium = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            large = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
            extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(32.dp)
        )
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.background,
            contentWindowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp),
            bottomBar = {
                NavigationBar(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .navigationBarsPadding(),
                    containerColor = colors.surfaceVariant,
                    tonalElevation = 4.dp,
                    windowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        modes.forEachIndexed { index, mode ->
                            ExpressiveNavigationItem(
                                modifier = Modifier.weight(1f),
                                mode = mode,
                                selected = activeIndex == index,
                                onClick = {
                                    activeIndex = index
                                    onSelect(index)
                                }
                            )
                        }
                    }
                }
            }
        ) { contentPadding: PaddingValues ->
            AndroidView(
                factory = { contentView.also { ViewCompat.requestApplyInsets(it) } },
                update = { view ->
                    ViewCompat.requestApplyInsets(view)
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
            )
        }
    }
}

@Composable
private fun ExpressiveNavigationItem(
    modifier: Modifier,
    mode: MaterialMode,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var rotationTarget by remember { mutableFloatStateOf(0f) }
    val initialShapeIndex = mode.initialShapeIndex % mode.shapeCycle.size
    var shapeIndex by remember { mutableIntStateOf(initialShapeIndex) }
    var morphFrom by remember { mutableStateOf(mode.shapeCycle[initialShapeIndex]) }
    var morphTo by remember { mutableStateOf(mode.shapeCycle[initialShapeIndex]) }
    val shapeProgress = remember { Animatable(1f) }
    val iconRotation by animateFloatAsState(
        targetValue = rotationTarget,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "modeIconRotation"
    )
    val indicatorScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.88f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "modeIndicatorScale"
    )
    val shape = MorphIndicatorShape(
        Morph(morphFrom, morphTo),
        shapeProgress.value,
        iconRotation / 360f
    )
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .then(modifier)
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = {
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                    if (!view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)) {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    }
                    rotationTarget += 360f
                    val nextIndex = (shapeIndex + 1) % mode.shapeCycle.size
                    morphFrom = mode.shapeCycle[shapeIndex]
                    morphTo = mode.shapeCycle[nextIndex]
                    shapeIndex = nextIndex
                    scope.launch {
                        shapeProgress.snapTo(0f)
                        shapeProgress.animateTo(
                            1f,
                            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                        )
                    }
                    onClick()
                }
            )
            .semantics {
                this.selected = selected
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = mode.indicatorWidth, height = mode.indicatorHeight)
                .graphicsLayer {
                    scaleX = indicatorScale
                    scaleY = indicatorScale
                }
                .then(
                    if (selected) {
                        Modifier.background(colors.primaryContainer, shape)
                    } else {
                        Modifier
                    }
                )
                .clip(shape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = mode.icon,
                contentDescription = mode.label,
                tint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                modifier = Modifier
                    .size(40.dp)
                    .graphicsLayer { rotationZ = iconRotation }
            )
        }
    }
}

/** Material 3 Expressive polygon morph with a rotating path during selection changes. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private class MorphIndicatorShape(
    private val morph: Morph,
    private val progress: Float,
    private val rotationProgress: Float
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        morph.toPath(progress.coerceIn(0f, 1f), path)
        val bounds = path.getBounds()
        val pathWidth = bounds.width.coerceAtLeast(0.001f)
        val pathHeight = bounds.height.coerceAtLeast(0.001f)
        val scale = minOf(size.width / pathWidth, size.height / pathHeight) * 0.92f
        val matrix = Matrix()
        matrix.reset()
        matrix.scale(scale, scale)
        matrix.rotateZ(rotationProgress * 360f)
        path.transform(matrix)
        val transformed = path.getBounds()
        path.translate(
            Offset(
                (size.width - transformed.width) / 2f - transformed.left,
                (size.height - transformed.height) / 2f - transformed.top
            )
        )
        return Outline.Generic(path)
    }
}

fun createLogAssistantMaterialView(
    context: android.content.Context,
    contentView: View,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
): ComposeView {
    return ComposeView(context).apply {
        setContent {
            LogAssistantMaterialHost(contentView, selectedIndex, onSelect)
        }
    }
}


