package com.logassistant.app.ui

import android.os.Build
import android.content.Context
import android.view.View
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.ComposeView
import androidx.core.view.ViewCompat
import com.logassistant.app.R
import io.github.wzhdgithub.liquidglass.GlassBarItem
import io.github.wzhdgithub.liquidglass.GlassShell
import io.github.wzhdgithub.liquidglass.isGlassBlurSupported

/**
 * Hosts the vendored KernelSU-derived LiquidGlassBar source. API 33+ uses the exact
 * Compose/AGSL implementation. Older devices keep the Java fallback with the same
 * interaction contract so Android 6.0 remains installable.
 */
@Composable
fun LogAssistantGlassHost(
    contentView: View,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    var barVisible by remember { mutableStateOf(true) }
    var activeIndex by remember { mutableIntStateOf(selectedIndex) }
    val items = remember {
        listOf(
            GlassBarItem(Icons.Default.History, "过去"),
            GlassBarItem(Icons.Default.Schedule, "未来"),
            GlassBarItem(Icons.Default.Bolt, "现在")
        )
    }

    GlassShell(
        glass = Build.VERSION.SDK_INT >= 33 && isGlassBlurSupported(),
        darkTheme = false,
        items = items,
        selectedIndex = activeIndex,
        onSelect = { index ->
            activeIndex = index
            onSelect(index)
        },
        snackbarHost = {},
        barVisible = barVisible,
        fallbackBar = {
            AndroidView(
                factory = { context ->
                    LiquidGlassBottomBar(context).apply {
                        setSelectedIndex(selectedIndex)
                        setOnModeSelectedListener { index ->
                            activeIndex = index
                            onSelect(index)
                        }
                    }
                },
                update = { bar ->
                    bar.setSelectedIndex(selectedIndex)
                    bar.setOnModeSelectedListener { index ->
                        activeIndex = index
                        onSelect(index)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(start = 18.dp, end = 18.dp, bottom = 12.dp)
                    .height(56.dp)
            )
        },
        content = { contentPadding ->
            AndroidView(
                factory = { contentView.also { ViewCompat.requestApplyInsets(it) } },
                update = { view ->
                    ViewCompat.requestApplyInsets(view)
                    view.findViewById<SpringScrollView>(R.id.mainScroll)?.setOnScrollChangeListener { _, _, y, _, oldY ->
                        barVisible = y <= oldY + 2
                    }
                },
                // GlassShell 的玻璃分支是悬浮底栏。把上游的 88dp 预留空间传给滚动
                // 容器，避免首页底部的“开始采集”行被半透明底栏盖住，同时仍保留
                // SpringScrollView 的越界回弹和向下滚动空间。
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
            )
        }
    )
}

fun createLogAssistantGlassView(
    context: Context,
    contentView: View,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
): ComposeView {
    return ComposeView(context).apply {
        setContent {
            LogAssistantGlassHost(contentView, selectedIndex, onSelect)
        }
    }
}
