package com.android.bilix.app.feature.video.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import com.android.bilix.app.core.ui.AppShapes
import com.android.bilix.app.core.ui.ContainerLevel

/**
 * Semantic shapes for the video detail surface.
 *
 * Detail cards and controls share the app container tokens so the page keeps the
 * Miuix curvature.
 */
object VideoDetailShapes {

    @Composable
    fun media(): Shape = AppShapes.container(ContainerLevel.Field)

    @Composable
    fun field(): Shape = AppShapes.container(ContainerLevel.Field)

    @Composable
    fun leadingIcon(): Shape = AppShapes.container(ContainerLevel.Chip)

    @Composable
    fun action(): Shape = AppShapes.container(ContainerLevel.Card)
}
