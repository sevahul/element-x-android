/*
 * Copyright (c) 2026 Element Creations Ltd.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.appnav

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import com.bumble.appyx.core.navigation.transition.ModifierTransitionHandler
import com.bumble.appyx.core.navigation.transition.TransitionDescriptor
import com.bumble.appyx.navmodel.backstack.BackStack
import com.bumble.appyx.navmodel.backstack.transitionhandler.rememberBackstackFader
import com.bumble.appyx.navmodel.backstack.transitionhandler.rememberBackstackSlider

/**
 * A TransitionHandler that uses fade transition when Placeholder is being removed,
 * a slide from the left for the settings, which open from the avatar at the top left like in Telegram,
 * and slide transition for all other cases.
 */
class LoggedInFlowTransitionHandler(
    private val backstack: BackStack<LoggedInFlowNode.NavTarget>,
    private val slider: ModifierTransitionHandler<LoggedInFlowNode.NavTarget, BackStack.State>,
    private val fader: ModifierTransitionHandler<LoggedInFlowNode.NavTarget, BackStack.State>,
    private val leftSlider: ModifierTransitionHandler<LoggedInFlowNode.NavTarget, BackStack.State> = LeftSlider(),
) : ModifierTransitionHandler<LoggedInFlowNode.NavTarget, BackStack.State>() {
    override fun createModifier(
        modifier: Modifier,
        transition: Transition<BackStack.State>,
        descriptor: TransitionDescriptor<LoggedInFlowNode.NavTarget, BackStack.State>
    ): Modifier {
        val isPlaceholderBeingRemoved = backstack.elements.value.any { element ->
            element.key.navTarget == LoggedInFlowNode.NavTarget.Placeholder &&
                element.targetState != BackStack.State.ACTIVE
        }
        val isSettingsMoving = backstack.elements.value.any { element ->
            element.key.navTarget is LoggedInFlowNode.NavTarget.Settings && element.fromState != element.targetState
        }
        val handler = when {
            isPlaceholderBeingRemoved -> fader
            isSettingsMoving -> leftSlider
            else -> slider
        }
        return handler.createModifier(modifier, transition, descriptor)
    }
}

/**
 * The backstack slider, mirrored: a new screen comes in from the left, and the one below it moves to the right.
 */
private class LeftSlider<NavTarget> : ModifierTransitionHandler<NavTarget, BackStack.State>() {
    override fun createModifier(
        modifier: Modifier,
        transition: Transition<BackStack.State>,
        descriptor: TransitionDescriptor<NavTarget, BackStack.State>
    ): Modifier = modifier.composed {
        val offset = transition.animateFloat(
            transitionSpec = { spring(stiffness = Spring.StiffnessMediumLow) },
            label = "leftSlider",
        ) { state ->
            when (state) {
                BackStack.State.CREATED, BackStack.State.DESTROYED -> -1f
                BackStack.State.ACTIVE -> 0f
                BackStack.State.STASHED -> 1f
            }
        }
        graphicsLayer { translationX = offset.value * size.width }
    }
}

@Composable
fun rememberLoggedInFlowTransitionHandler(
    backstack: BackStack<LoggedInFlowNode.NavTarget>,
): ModifierTransitionHandler<LoggedInFlowNode.NavTarget, BackStack.State> {
    val slider = rememberBackstackSlider<LoggedInFlowNode.NavTarget>(
        transitionSpec = { spring(stiffness = Spring.StiffnessMediumLow) },
    )
    val fader = rememberBackstackFader<LoggedInFlowNode.NavTarget>(
        transitionSpec = { spring(stiffness = Spring.StiffnessMediumLow) },
    )
    return remember(backstack, slider, fader) {
        LoggedInFlowTransitionHandler(backstack, slider, fader)
    }
}
