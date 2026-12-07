package io.github.stivengjekaj.inlay.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** The colors of the Inlay app screens. They match the logo: ink, paper, and amber. */
object InlayColors {
    val ink = Color(0xFF15171C)
    val surface = Color(0xFF1E2128)
    val seam = Color(0xFF0A0B0E)
    val paper = Color(0xFFEEEAE0)
    val muted = Color(0xFF9A9CA3)
    val amber = Color(0xFFF4B23E)
}

@Composable
fun InlayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = InlayColors.amber,
            onPrimary = InlayColors.ink,
            background = InlayColors.ink,
            onBackground = InlayColors.paper,
            surface = InlayColors.surface,
            onSurface = InlayColors.paper,
            onSurfaceVariant = InlayColors.muted
        ),
        content = content
    )
}
