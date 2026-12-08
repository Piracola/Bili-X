package com.android.bilix.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import top.yukonga.miuix.kmp.squircle.squircleBackground

/** 所有圆角浅层统一走 Miuix 的连续曲率。 */
@Composable
fun Modifier.adaptiveSquircleBackground(
    color: Color,
    cornerRadius: Dp
): Modifier = squircleBackground(color = color, cornerRadius = cornerRadius)
