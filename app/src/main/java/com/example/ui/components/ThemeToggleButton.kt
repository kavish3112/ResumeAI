package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.example.ui.theme.LocalThemeController

/**
 * Global Light/Dark mode toggle button connected to [LocalThemeController].
 * Accessible across all TopAppBars for late-night resume editing.
 */
@Composable
fun ThemeToggleButton(
    modifier: Modifier = Modifier
) {
    val controller = LocalThemeController.current
    val isDark = controller.isDarkTheme

    IconButton(
        onClick = controller.onToggleTheme,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("global_theme_toggle_button")
    ) {
        Crossfade(targetState = isDark, label = "theme_icon_crossfade") { dark ->
            Icon(
                imageVector = if (dark) Icons.Default.LightMode else Icons.Default.DarkMode,
                contentDescription = if (dark) "Switch to Light Mode" else "Switch to Dark Mode",
                tint = if (dark) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
