package com.example.indigo.components

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.OverlayClip
import androidx.compose.animation.SharedTransitionScope.ResizeMode
import androidx.compose.animation.SharedTransitionScope.SharedContentState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Connects a card to the page that it opens. The navigation host supplies it for each entry.
 *
 * @property isGestureActive True while a finger drives the transition instead of the clock.
 * @property entersByGesture True when a back gesture brought this entry on screen.
 */
class SharedCardScope(
    val transition: SharedTransitionScope,
    val visibility: AnimatedVisibilityScope,
    val entersByGesture: Boolean,
    val isGestureActive: () -> Boolean,
)

/**
 * Null outside the navigation host, such as in previews, and when list and detail panes share the
 * window. Cards then have no shared motion.
 */
val LocalSharedCard = compositionLocalOf<SharedCardScope?> { null }

/**
 * The list end of the transition. The card travels on top of the page and fades into it, so it
 * needs no backing of its own. The page needs the same [key].
 */
@Composable
fun Modifier.sharedCard(key: Any): Modifier {
    val scope = LocalSharedCard.current ?: return this
    return with(scope.transition) {
        this@sharedCard.sharedBounds(
            rememberSharedContentState(key),
            scope.visibility,
            enter = cardEnter(scope),
            exit = fadeOut(tween(CardFade)),
            boundsTransform = cardBounds(scope),
            resizeMode = ResizeMode.scaleToBounds(ContentScale.FillWidth, Alignment.TopCenter),
            zIndexInOverlay = 1f,
            clipInOverlayDuringTransition = CardOverlayClip,
        )
    }
}

/**
 * The page end: a solid sheet with an edge and a shadow, which starts as the card and ends as the
 * page. The content keeps its full layout and only scales with the sheet.
 */
@Composable
fun Modifier.sharedPage(key: Any): Modifier {
    val scope = LocalSharedCard.current ?: return this
    val page = remember { PageSize() }
    val card = IndigoDepth.card
    val screen = IndigoDepth.screen
    val edge = MaterialTheme.colorScheme.outlineVariant
    return with(scope.transition) {
        this@sharedPage.sharedBounds(
                rememberSharedContentState(key),
                scope.visibility,
                // Solid from the first frame to the last. The card does all of the fading.
                enter = EnterTransition.None,
                exit = ExitTransition.None,
                boundsTransform = cardBounds(scope),
                resizeMode = ResizeMode.RemeasureToBounds,
            )
            .graphicsLayer {
                val lift = page.lift(size.width, this)
                if (lift > 0f) {
                    shape = RoundedCornerShape(CardCorner * lift)
                    softShadow(IndigoDepth.PageElevation.toPx() * lift)
                    clip = true
                }
            }
            .drawWithContent {
                val lift = page.lift(size.width, this)
                if (lift == 0f) drawContent()
                else {
                    drawRect(lerp(screen, card, lift))
                    drawContent()
                    drawRoundRect(
                        edge.copy(alpha = lift),
                        cornerRadius = CornerRadius((CardCorner * lift).toPx()),
                        // The outer half falls outside the clip, which leaves one dp.
                        style = Stroke(2.dp.toPx()),
                    )
                }
            }
            .layout { measurable, constraints ->
                if (isLookingAhead) page.full = IntSize(constraints.maxWidth, constraints.maxHeight)
                val full = page.full
                val placeable =
                    measurable.measure(
                        if (full == IntSize.Zero) constraints
                        else Constraints.fixed(full.width, full.height)
                    )
                layout(constraints.maxWidth, constraints.maxHeight) {
                    if (full == IntSize.Zero || constraints.maxWidth == full.width)
                        placeable.place(0, 0)
                    else
                        placeable.placeWithLayer(0, 0) {
                            scaleX = constraints.maxWidth / full.width.toFloat()
                            scaleY = scaleX
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                }
            }
    }
}

/** Remembers the size of the settled page, while the sheet around it has any other size. */
private class PageSize {
    var full = IntSize.Zero

    /** 1 while the sheet is a card, 0 once it is the page. Follows the sheet, not a clock. */
    fun lift(width: Float, density: Density): Float {
        if (full == IntSize.Zero) return 0f
        val inset = with(density) { CardInset.toPx() }
        // Keeps its edge for most of the way, and gives it up as it lands.
        return ((full.width - width) / inset * 4f).coerceIn(0f, 1f)
    }
}

private fun cardEnter(scope: SharedCardScope): EnterTransition =
    when {
        // The eased sheet is almost as small as the card by now.
        !scope.entersByGesture ->
            fadeIn(tween(CardFade, delayMillis = IndigoMotion.Return - CardFade))
        // Under a finger the sheet shrinks evenly, so the card has to wait longer for it.
        ValueAnimator.areAnimatorsEnabled() ->
            fadeIn(tween(GestureFade, delayMillis = IndigoMotion.Return - GestureFade))
        else -> fadeIn(snap(delayMillis = IndigoMotion.Return))
    }

private fun cardBounds(scope: SharedCardScope) = BoundsTransform { from, to ->
    val closes = to.width < from.width
    val duration = if (closes) IndigoMotion.Return else IndigoMotion.Transform
    when {
        !scope.isGestureActive() -> tween(duration, easing = IndigoMotion.Decelerate)
        // The finger is the easing. A curve would run ahead of it.
        ValueAnimator.areAnimatorsEnabled() -> tween(duration, easing = LinearEasing)
        // The animator scale cannot stop a gesture, so the page waits for the release.
        else -> snap(delayMillis = duration)
    }
}

private val CardCorner = 16.dp
/** Cards keep 16 dp to each side of the screen. */
private val CardInset = 32.dp
private const val CardFade = 110
private const val GestureFade = 48

private object CardOverlayClip : OverlayClip {
    private val path = Path()

    override fun getClipPath(
        sharedContentState: SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path {
        path.rewind()
        path.addRoundRect(RoundRect(bounds, CornerRadius(with(density) { CardCorner.toPx() })))
        return path
    }
}
