package com.droply.app.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

object MotionTokens {
    const val FAST_MS: Int = 150
    const val MEDIUM_MS: Int = 280
    const val SLOW_MS: Int = 420

    const val SPRING_DAMPING_RATIO: Float = 0.78f
    const val SPRING_STIFFNESS: Float = 420f

    fun <T> fastTween(): TweenSpec<T> = tween(
        durationMillis = FAST_MS,
        easing = FastOutSlowInEasing
    )

    fun <T> mediumTween(): TweenSpec<T> = tween(
        durationMillis = MEDIUM_MS,
        easing = FastOutSlowInEasing
    )

    fun <T> slowTween(): TweenSpec<T> = tween(
        durationMillis = SLOW_MS,
        easing = FastOutSlowInEasing
    )

    fun <T> tactileSpring(
        dampingRatio: Float = SPRING_DAMPING_RATIO,
        stiffness: Float = SPRING_STIFFNESS
    ): SpringSpec<T> = spring(
        dampingRatio = dampingRatio,
        stiffness = stiffness
    )

    fun <T> gentleSpring(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
}
