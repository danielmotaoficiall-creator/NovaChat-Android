package com.novachat.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/**
 * Disciplined Motion Design tokens for NovaChat 2.0.
 * Zero arbitrary durations scattered across components; respects reducedMotion flag.
 */
object NovaMotion {
    const val FastMs = 120
    const val StandardMs = 240
    const val EmphasizedMs = 360

    val EmphasizedDecelerate = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    fun duration(baseMs: Int, reducedMotion: Boolean): Int = if (reducedMotion) 1 else baseMs

    fun <T> fastTween(reducedMotion: Boolean = false): TweenSpec<T> = tween(
        durationMillis = duration(FastMs, reducedMotion),
        easing = EmphasizedDecelerate
    )

    fun <T> standardTween(reducedMotion: Boolean = false): TweenSpec<T> = tween(
        durationMillis = duration(StandardMs, reducedMotion),
        easing = EmphasizedDecelerate
    )

    fun <T> emphasizedTween(reducedMotion: Boolean = false): TweenSpec<T> = tween(
        durationMillis = duration(EmphasizedMs, reducedMotion),
        easing = EmphasizedDecelerate
    )

    fun <T> tactileSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.82f,
        stiffness = 420f
    )
}
