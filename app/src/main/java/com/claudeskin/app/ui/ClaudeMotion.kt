package com.claudeskin.app.ui

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * Motion tokens mirroring the Material 3 Expressive spring sets.
 *
 * Spatial springs are slightly under-damped so movement settles with a small
 * overshoot; effect springs are critically damped so opacity and colour never
 * flash past their target. Sizes pick the speed: fast for small controls,
 * default for partial surfaces, slow for full-screen changes.
 */
object ClaudeMotion {

    fun <T> fastSpatial(): FiniteAnimationSpec<T> =
        spring(dampingRatio = 0.6f, stiffness = 800f)

    fun <T> spatial(): FiniteAnimationSpec<T> =
        spring(dampingRatio = 0.8f, stiffness = 380f)

    fun <T> slowSpatial(): FiniteAnimationSpec<T> =
        spring(dampingRatio = 0.8f, stiffness = 200f)

    fun <T> effects(): FiniteAnimationSpec<T> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 1600f)

    fun <T> fastEffects(): FiniteAnimationSpec<T> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 3800f)

    val offsetSpatial: FiniteAnimationSpec<IntOffset> = spatial()
    val sizeSpatial: FiniteAnimationSpec<IntSize> = spatial()

    /** Content cross-fades read best with a short, non-bouncy tween. */
    fun fade(): FiniteAnimationSpec<Float> = tween(durationMillis = 180)

    /** Mirror of the reference app's decelerate_interpolator (res/anim enter sets). */
    val decelerate: Easing = Easing { fraction -> 1f - (1f - fraction) * (1f - fraction) }

    /** Enter spec for anchored surfaces (menus, sheets): scale 0.9→1.0, decelerate. */
    fun <T> enter(durationMillis: Int = 200): FiniteAnimationSpec<T> =
        tween(durationMillis = durationMillis, easing = decelerate)

    val menuFade: FiniteAnimationSpec<Float> = tween(durationMillis = 166, easing = decelerate)
}
