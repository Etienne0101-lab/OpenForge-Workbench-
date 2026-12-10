package com.openforge.workbench.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * v1.2.0 — Claude-like streamlined theme: warm paper background, quiet
 * surfaces, one terracotta accent. The point of the redesign is that the
 * chat is the app: chrome recedes, the conversation and its artifacts
 * are the content. No extra dependency is needed for this palette.
 */
private val ClaudeAccent = Color(0xFFC96442)
private val ClaudePaper = Color(0xFFFAF9F5)
private val ClaudeSurface = Color(0xFFFFFFFF)
private val ClaudeInk = Color(0xFF1F1F1F)
private val ClaudeMuted = Color(0xFF6B6B66)

@Composable
fun WorkbenchTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = ClaudeAccent,
            onPrimary = Color.White,
            background = ClaudePaper,
            onBackground = ClaudeInk,
            surface = ClaudeSurface,
            onSurface = ClaudeInk,
            surfaceVariant = Color(0xFFF0EEE6),
            onSurfaceVariant = ClaudeMuted,
            secondary = ClaudeMuted,
        ),
        content = content,
    )
}
