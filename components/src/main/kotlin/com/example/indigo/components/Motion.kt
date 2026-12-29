package com.example.indigo.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Shared timing. Compose scales every animation by the system animator duration scale, so all of
 * these jump to their end state when the user removes animations.
 */
object IndigoMotion {
    /** Fast start and a long settle, for things that arrive. */
    val Decelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

    const val Quick = 120
    const val Standard = 260
    const val Transform = 420
    /** Going back is quicker than going in. */
    const val Return = 320
}

/**
 * 0 at rest, 1 when fully pressed. A quick tap still plays the whole way down, because a scrolling
 * parent delays the press until the finger is almost up again.
 */
@Composable
fun rememberPressProgress(interactions: InteractionSource): State<Float> {
    val press = remember { Animatable(0f) }
    LaunchedEffect(interactions) {
        var release: Job? = null
        interactions.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    release?.cancel()
                    press.animateTo(1f, tween(60))
                }
                is PressInteraction.Release,
                is PressInteraction.Cancel -> release = launch {
                        press.animateTo(0f, spring(stiffness = 700f))
                    }
            }
        }
    }
    return press.asState()
}

/** Press feedback for controls that keep their own container, such as Material buttons. */
@Composable
fun Modifier.pressScale(interactions: InteractionSource, pressedScale: Float = 0.96f): Modifier {
    val press = rememberPressProgress(interactions)
    return graphicsLayer {
        val scale = 1f - (1f - pressedScale) * press.value
        scaleX = scale
        scaleY = scale
    }
}

/** Fades and lifts content once, when it replaces something else on the screen. */
@Composable
fun Appear(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val state = remember { MutableTransitionState(false) }.apply { targetState = true }
    AnimatedVisibility(
        state,
        modifier,
        enter =
            fadeIn(tween(IndigoMotion.Standard)) +
                slideInVertically(tween(IndigoMotion.Standard, easing = IndigoMotion.Decelerate)) {
                    it / 16
                },
        exit = fadeOut(tween(IndigoMotion.Quick)),
    ) {
        content()
    }
}

/** Opens and closes a gap for content that comes and goes inside a form. */
@Composable
fun Reveal(visible: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible,
        modifier,
        enter =
            expandVertically(tween(IndigoMotion.Standard, easing = IndigoMotion.Decelerate)) +
                fadeIn(tween(IndigoMotion.Standard)),
        exit =
            shrinkVertically(tween(IndigoMotion.Standard, easing = IndigoMotion.Decelerate)) +
                fadeOut(tween(IndigoMotion.Quick)),
    ) {
        content()
    }
}

/**
 * Shows an error while [message] is set, and keeps its text while it leaves. Padding in [modifier]
 * opens and closes with the text.
 */
@Composable
fun RevealError(message: String?, modifier: Modifier = Modifier) {
    var last by remember { mutableStateOf(message) }
    LaunchedEffect(message) { if (message != null) last = message }
    Reveal(message != null) { (message ?: last)?.let { ErrorText(it, modifier) } }
}
