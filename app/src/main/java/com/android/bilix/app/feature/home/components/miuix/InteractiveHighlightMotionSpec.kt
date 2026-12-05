package com.android.bilix.app.feature.home.components.miuix

import androidx.compose.animation.core.SpringSpec
import androidx.compose.ui.geometry.Offset
import com.android.bilix.app.core.ui.components.appPressHighlightPressSpec
import com.android.bilix.app.core.ui.components.appPressHighlightPositionSpec

internal fun interactiveHighlightPressSpec(): SpringSpec<Float> = appPressHighlightPressSpec()

internal fun interactiveHighlightPositionSpec(): SpringSpec<Offset> = appPressHighlightPositionSpec()
