package com.feng.randomreminder.ui.animation

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable

@Immutable
data class AppMotionDurations(
    val quick: Int = 120,
    val standard: Int = 190,
    val emphasized: Int = 240,
    val depthEnter: Int = 260,
    val depthExit: Int = 220,
    val slow: Int = 280
)

object AppMotion {
    val durations = AppMotionDurations()

    val standardEasing: Easing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)
    val emphasizedEasing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val depthEasing: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    fun <T> quickSpec(): TweenSpec<T> = tween(
        durationMillis = durations.quick,
        easing = standardEasing
    )

    fun <T> standardSpec(): TweenSpec<T> = tween(
        durationMillis = durations.standard,
        easing = standardEasing
    )

    fun <T> emphasizedSpec(): TweenSpec<T> = tween(
        durationMillis = durations.emphasized,
        easing = emphasizedEasing
    )

    fun <T> depthEnterSpec(): TweenSpec<T> = tween(
        durationMillis = durations.depthEnter,
        easing = depthEasing
    )

    fun <T> depthExitSpec(): TweenSpec<T> = tween(
        durationMillis = durations.depthExit,
        easing = depthEasing
    )
}
