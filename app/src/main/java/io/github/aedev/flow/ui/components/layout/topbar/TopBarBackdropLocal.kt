package io.github.aedev.flow.ui.components.layout.topbar

import androidx.compose.runtime.staticCompositionLocalOf

/** Whether a top bar renders transparently over a blurred backdrop (Flow upstream contract). */
val LocalTopBarOverBackdrop = staticCompositionLocalOf { false }
