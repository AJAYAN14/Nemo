package com.jian.nemo.core.ui.animation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.IntOffset

/**
 * 界面切换动画：子界面推入与返回物理弹簧视差转场
 */
object NemoNavigationAnimations {

    private val slideSpringSpec = spring(
        dampingRatio = 0.94f,
        stiffness = 420f,
        visibilityThreshold = IntOffset.VisibilityThreshold
    )

    fun enterTransition(): EnterTransition {
        return slideInHorizontally(
            initialOffsetX = { fullWidth -> fullWidth },
            animationSpec = slideSpringSpec
        )
    }

    fun exitTransition(): ExitTransition {
        return slideOutHorizontally(
            targetOffsetX = { fullWidth -> -(fullWidth * 3) / 10 },
            animationSpec = slideSpringSpec
        )
    }

    fun popEnterTransition(): EnterTransition {
        return slideInHorizontally(
            initialOffsetX = { fullWidth -> -(fullWidth * 3) / 10 },
            animationSpec = slideSpringSpec
        )
    }

    fun popExitTransition(): ExitTransition {
        return slideOutHorizontally(
            targetOffsetX = { fullWidth -> fullWidth },
            animationSpec = slideSpringSpec
        )
    }
}



