package com.logassistant.app.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.ViewCompat
import android.view.View

private val LogAssistantColors = lightColorScheme(
    primary = Color(0xFF2457D6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE2FF),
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

private data class MaterialMode(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
fun LogAssistantMaterialHost(
    contentView: View,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    var activeIndex by remember { mutableIntStateOf(selectedIndex.coerceIn(0, 2)) }
    val modes = remember {
        listOf(
            MaterialMode("过去", Icons.Default.History),
            MaterialMode("未来", Icons.Default.Schedule),
            MaterialMode("现在", Icons.Default.Bolt)
        )
    }

    MaterialTheme(colorScheme = LogAssistantColors) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = LogAssistantColors.background,
            bottomBar = {
                NavigationBar(
                    containerColor = LogAssistantColors.surface,
                    tonalElevation = 3.dp
                ) {
                    modes.forEachIndexed { index, mode ->
                        NavigationBarItem(
                            selected = activeIndex == index,
                            onClick = {
                                activeIndex = index
                                onSelect(index)
                            },
                            icon = {
                                Icon(mode.icon, contentDescription = mode.label)
                            },
                            label = { Text(mode.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = LogAssistantColors.onPrimaryContainer,
                                selectedTextColor = LogAssistantColors.onSurface,
                                indicatorColor = LogAssistantColors.primaryContainer,
                                unselectedIconColor = LogAssistantColors.onSurfaceVariant,
                                unselectedTextColor = LogAssistantColors.onSurfaceVariant
                            )
                        )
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
