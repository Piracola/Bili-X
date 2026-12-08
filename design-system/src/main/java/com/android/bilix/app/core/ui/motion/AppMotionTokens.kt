package com.android.bilix.app.core.ui.motion

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset
import com.android.bilix.app.core.theme.AppNativeChromeTokens
import top.yukonga.miuix.kmp.anim.folmeSpring

fun <T> emphasizedEnterTween(durationMillis: Int): TweenSpec<T> =
    tween(durationMillis = durationMillis, easing = AppMotionEasing.EmphasizedEnter)

fun <T> emphasizedExitTween(durationMillis: Int): TweenSpec<T> =
    tween(durationMillis = durationMillis, easing = AppMotionEasing.EmphasizedExit)

fun <T> continuityTween(durationMillis: Int): TweenSpec<T> =
    tween(durationMillis = durationMillis, easing = AppMotionEasing.Continuity)

fun <T> iosMorphTween(durationMillis: Int): TweenSpec<T> =
    tween(durationMillis = durationMillis, easing = AppMotionEasing.IosEaseInOut)

internal fun <T> gentleEnterTween(durationMillis: Int): TweenSpec<T> =
    tween(durationMillis = durationMillis, easing = AppMotionEasing.GentleEnter)

fun <T> softLandingSpring(): SpringSpec<T> =
    spring(
        dampingRatio = 0.86f,
        stiffness = 340f
    )

fun interactiveSnapSpring(): SpringSpec<Float> =
    spring(
        dampingRatio = 0.84f,
        stiffness = 420f
    )

/** Navigation expands and settles on one continuous trajectory with iOS-like restrained damping. */
fun scrollCompactExpansionSpring(): SpringSpec<Float> =
    spring(dampingRatio = 0.84f, stiffness = 380f)

fun pullRefreshReleaseSpring(): SpringSpec<Float> =
    spring(
        dampingRatio = 0.96f,
        stiffness = 520f
    )

internal fun expressiveSnapSpring(): SpringSpec<Float> =
    spring(
        dampingRatio = 0.82f,
        stiffness = 460f
    )

internal fun pressFeedbackSpring(): SpringSpec<Float> =
    spring(
        dampingRatio = 1f,
        stiffness = 1000f,
        visibilityThreshold = 0.001f
    )

internal fun selectionSpring(): SpringSpec<Float> =
    spring(
        dampingRatio = 0.82f,
        stiffness = 500f
    )

fun indicatorSpring(): SpringSpec<Float> =
    spring(
        dampingRatio = 0.7f,
        stiffness = Spring.StiffnessMedium
    )

/**
 * 单一运动 token 表。Screens should call these accessors instead of writing
 * literal `tween(...)` / `spring(...)` calls. Durations are single-sourced from
 * [AppNativeChromeTokens].
 */
object AppMotionTokens {

    fun <T> standardSpec(): FiniteAnimationSpec<T> =
        continuityTween(AppNativeChromeTokens.motionStandardMillis)

    fun <T> emphasizedSpec(): FiniteAnimationSpec<T> =
        emphasizedEnterTween(AppNativeChromeTokens.motionEmphasizedMillis)

    fun <T> expressiveSpec(): FiniteAnimationSpec<T> = tween(
        durationMillis = AppNativeChromeTokens.expressiveMotionDurationMillis,
        easing = AppMotionEasing.EmphasizedExit
    )

    fun <T> spatialSpec(): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.82f,
        stiffness = 380f
    )

    // Miuix / Xiaomi HyperOS 官方 Folme 物理弹簧阻尼体系

    /** Miuix 默认交互弹簧 (damping=0.95, response=0.35s) */
    fun <T> folmeDefaultSpring(): SpringSpec<T> = folmeSpring(damping = 0.95f, response = 0.35f)

    /** Miuix 弹窗窗口弹簧 (damping=0.90, response=0.30s) */
    fun <T> folmeDialogSpring(): SpringSpec<T> = folmeSpring(damping = 0.90f, response = 0.30f)

    /** Miuix 底部抽屉回弹弹簧 (damping=0.85, response=0.40s) */
    fun <T> folmeBottomSheetSpring(): SpringSpec<T> = folmeSpring(damping = 0.85f, response = 0.40f)

    /** Miuix 按压下沉回弹弹簧 (dampingRatio=0.80, stiffness=600) */
    fun <T> folmePressSpring(): SpringSpec<T> = spring(dampingRatio = 0.80f, stiffness = 600f)

    /** 自定义参数的 Folme 弹簧规范 */
    fun <T> folmeSpringSpec(
        damping: Float = 0.95f,
        response: Float = 0.35f,
    ): SpringSpec<T> = folmeSpring(damping = damping, response = response)

    fun <T> bottomSheetSlideSpec(): FiniteAnimationSpec<T> =
        continuityTween(AppNativeChromeTokens.motionStandardMillis)

    /** 抽屉淡入沿用鸣入曲线，淡出沿用退出曲线。 */
    fun <T> bottomSheetFadeEnterSpec(): FiniteAnimationSpec<T> = emphasizedSpec()

    fun <T> bottomSheetFadeExitSpec(): FiniteAnimationSpec<T> = expressiveSpec()

    fun bottomSheetSlideExitSpec(): FiniteAnimationSpec<IntOffset> =
        emphasizedExitTween(AppNativeChromeTokens.expressiveMotionDurationMillis)
}
