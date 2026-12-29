package com.example.indigo.feature.root

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import com.example.indigo.components.IndigoDepth
import com.example.indigo.components.IndigoMotion
import com.example.indigo.components.LocalSharedCard
import com.example.indigo.components.SharedCardScope
import com.example.indigo.components.sharedPage
import com.example.indigo.components.softShadow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first

private const val CardKey = "indigo.card"

/** Marks a page that grows out of the card with the same key, when it has the window to itself. */
internal fun opensFromCard(key: Any): Map<String, Any> = mapOf(CardKey to key)

private val NavigationEventDispatcher.isGestureActive: Boolean
    get() = transitionState.value is NavigationEventTransitionState.InProgress

/**
 * Gives each entry its motion. A page that [opensFromCard] shares its bounds with that card, and
 * any other page lifts off the one beneath it when a back gesture takes it away. Pass a null [host]
 * when panes share the window: the card and its page are then visible together.
 */
@Composable
internal fun rememberMotionNavEntryDecorator(
    host: SharedTransitionScope?
): NavEntryDecorator<NavKey> =
    remember(host) {
        NavEntryDecorator { entry ->
            val visibility = LocalNavAnimatedContentScope.current
            val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
            val scope =
                remember(visibility, dispatcher) {
                    host?.let {
                        SharedCardScope(
                            it,
                            visibility,
                            entersByGesture = dispatcher?.isGestureActive == true,
                        ) {
                            dispatcher?.isGestureActive == true
                        }
                    }
                }
            CompositionLocalProvider(LocalSharedCard provides scope) {
                val card = entry.metadata[CardKey]
                Box(if (card != null) Modifier.sharedPage(card) else Modifier.liftedExit()) {
                    entry.Content()
                }
            }
        }
    }

/** Both pages have the same color, so without an edge the back preview reads as a cut. */
@Composable
private fun Modifier.liftedExit(): Modifier {
    val held = backGestureHolds()
    val lift =
        LocalNavAnimatedContentScope.current.transition.animateFloat(
            { tween(IndigoMotion.Quick) },
            label = "page lift",
        ) {
            if (it == EnterExitState.PostExit) 1f else 0f
        }
    val edge = MaterialTheme.colorScheme.outlineVariant
    return fillMaxSize()
        .graphicsLayer {
            if (held.value && lift.value > 0f) {
                shape = RoundedCornerShape(LiftedCorner * lift.value)
                softShadow(IndigoDepth.PageElevation.toPx() * lift.value)
                clip = true
            }
        }
        .drawWithContent {
            drawContent()
            if (held.value && lift.value > 0f)
                drawRoundRect(
                    edge.copy(alpha = lift.value),
                    cornerRadius = CornerRadius((LiftedCorner * lift.value).toPx()),
                    // The outer half falls outside the clip, which leaves one dp.
                    style = Stroke(2.dp.toPx()),
                )
        }
}

private val LiftedCorner = 28.dp

/** True from the start of a back gesture until this page has left or has settled again. */
@Composable
private fun backGestureHolds(): State<Boolean> {
    val held = remember { mutableStateOf(false) }
    val transition = LocalNavAnimatedContentScope.current.transition
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher
    LaunchedEffect(transition, dispatcher) {
        dispatcher?.transitionState?.collectLatest { gesture ->
            if (gesture is NavigationEventTransitionState.InProgress)
                held.value = ValueAnimator.areAnimatorsEnabled()
            else {
                snapshotFlow {
                    transition.currentState == EnterExitState.Visible &&
                        transition.targetState == EnterExitState.Visible
                }
                    .first { it }
                held.value = false
            }
        }
    }
    return held
}

private typealias SceneTransition = AnimatedContentTransitionScope<Scene<NavKey>>

/** A scene with more than one pane shows the card beside its page. */
private val Scene<NavKey>.opensFromCard: Boolean
    get() = entries.size == 1 && CardKey in entries.single().metadata

/** Going deeper moves left, and going back moves right. */
private fun sharedAxis(direction: Int) =
    (slideInHorizontally(tween(IndigoMotion.Return, easing = IndigoMotion.Decelerate)) {
        direction * it / 10
    } + fadeIn(tween(210, delayMillis = 50))) togetherWith
        (slideOutHorizontally(tween(IndigoMotion.Return, easing = IndigoMotion.Decelerate)) {
            -direction * it / 10
        } + fadeOut(tween(110)))

internal fun SceneTransition.forwardTransition(): ContentTransform =
    // The card becomes the page, so the list only has to get out of its way.
    if (targetState.opensFromCard)
        fadeIn(tween(IndigoMotion.Standard)) togetherWith fadeOut(tween(160))
    else sharedAxis(direction = 1)

internal fun SceneTransition.backTransition(): ContentTransform =
    // The list is in place from the first frame, and the page shrinks onto its card.
    if (initialState.opensFromCard)
        EnterTransition.None togetherWith fadeOut(tween(IndigoMotion.Standard))
    else sharedAxis(direction = -1)

/**
 * The gesture drives this one, so it is linear: a curve would run ahead of the finger. The page
 * shrinks away from the edge that the finger holds, and stays inside the opposite one.
 */
internal fun SceneTransition.predictiveBackTransition(edge: Int): ContentTransform {
    if (initialState.opensFromCard) return backTransition()
    // The animator scale cannot stop a gesture, so this page waits for the release instead.
    if (!ValueAnimator.areAnimatorsEnabled())
        return EnterTransition.None togetherWith fadeOut(snap(delayMillis = IndigoMotion.Transform))
    val direction = if (edge == NavigationEvent.EDGE_RIGHT) -1 else 1
    return EnterTransition.None togetherWith
        (scaleOut(tween(IndigoMotion.Transform, easing = LinearEasing), targetScale = 0.9f) +
            slideOutHorizontally(tween(IndigoMotion.Transform, easing = LinearEasing)) {
                direction * it / 25
            } +
            // Two readable pages must not overlap under the finger, so the fade waits for the end.
            fadeOut(tween(GestureFade, delayMillis = IndigoMotion.Transform - GestureFade)))
}

private const val GestureFade = 56
