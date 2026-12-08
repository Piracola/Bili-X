package com.android.bilix.app.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import com.android.bilix.app.core.ui.currentAppContentColor
import com.android.bilix.app.core.ui.renderer.miuix.AppMiuixIcon

@Composable
fun AppIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = currentAppContentColor(),
) = AppMiuixIcon(imageVector, contentDescription, modifier, tint)

@Composable
fun AppIcon(
    bitmap: ImageBitmap,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = currentAppContentColor(),
) = AppMiuixIcon(bitmap, contentDescription, modifier, tint)

@Composable
fun AppIcon(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = currentAppContentColor(),
) = AppMiuixIcon(painter, contentDescription, modifier, tint)

@Composable
fun AppIcon(
    painter: Painter,
    tint: ColorProducer?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) = AppMiuixIcon(painter, tint, contentDescription, modifier)
