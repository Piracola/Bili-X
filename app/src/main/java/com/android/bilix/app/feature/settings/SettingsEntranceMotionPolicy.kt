package com.android.bilix.app.feature.settings

import com.android.bilix.app.core.ui.adaptive.MotionTier
import com.android.bilix.app.core.ui.adaptive.resolveEffectiveMotionTier

internal fun resolveAnimationSettingsCardMotionTier(
    baseTier: MotionTier
): MotionTier = resolveEffectiveMotionTier(
    baseTier = baseTier,
    animationEnabled = true
)

internal fun shouldStartSettingsEntrance(
    entranceEnabled: Boolean,
    navigationTransitionRunning: Boolean,
): Boolean = entranceEnabled && !navigationTransitionRunning
