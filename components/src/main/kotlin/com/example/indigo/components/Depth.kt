package com.example.indigo.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp

/**
 * Surface levels, from back to front. Levels differ in tone, shadow, and edge light, never in hue,
 * so they also read in the monochromatic system theme. Neighboring Material container roles are
 * only two tones apart, which looks flat, so these skip roles: a raised surface is lighter than the
 * one behind it in both themes.
 */
object IndigoDepth {
    val screen: Color
        @Composable
        @ReadOnlyComposable
        get() =
            with(MaterialTheme.colorScheme) { if (isDarkSurface()) surface else surfaceContainer }

    /** App bars above scrolled content. */
    val bar: Color
        @Composable
        @ReadOnlyComposable
        get() =
            with(MaterialTheme.colorScheme) {
                if (isDarkSurface()) surfaceContainer else surfaceContainerLow
            }

    val card: Color
        @Composable
        @ReadOnlyComposable
        get() =
            with(MaterialTheme.colorScheme) {
                if (isDarkSurface()) surfaceContainerHigh else surfaceContainerLowest
            }

    /** Dialogs and sheets. */
    val sheet: Color
        @Composable
        @ReadOnlyComposable
        get() =
            with(MaterialTheme.colorScheme) {
                if (isDarkSurface()) surfaceContainer else surfaceContainerLow
            }

    val CardShape: Shape = RoundedCornerShape(16.dp)
    val FieldShape: Shape = CardShape
    val CardElevation = 4.dp
    val PressedElevation = 1.dp
    val ButtonElevation = 6.dp
    /** A whole page that leaves the one beneath it. */
    val PageElevation = 16.dp

    /**
     * Softens the shadow of the app's own surfaces without shrinking it: size follows elevation,
     * strength follows alpha. Menus keep the full platform shadow, because they float above all.
     */
    val Shadow = Color.Black.copy(alpha = 0.6f)

    /** Material's resting border is as dark as secondary text, which outweighs the content. */
    @Composable
    fun fieldColors(): TextFieldColors =
        with(MaterialTheme.colorScheme) {
            OutlinedTextFieldDefaults.colors(unfocusedBorderColor = outlineVariant)
        }

    /** The bar shares the screen level at rest and rises when content scrolls beneath it. */
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun appBarColors(): TopAppBarColors =
        TopAppBarDefaults.topAppBarColors(
            containerColor = screen,
            scrolledContainerColor = bar,
        )
}

@Composable
@ReadOnlyComposable
internal fun isDarkSurface(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f

/** Sets the elevation in pixels, with the shadow strength of [IndigoDepth.Shadow]. */
fun GraphicsLayerScope.softShadow(elevation: Float) {
    shadowElevation = elevation
    ambientShadowColor = IndigoDepth.Shadow
    spotShadowColor = IndigoDepth.Shadow
}

/** The same shadow for a component that draws its own container, such as a Material button. */
fun Modifier.softShadow(elevation: Dp, shape: Shape): Modifier =
    shadow(elevation, shape, ambientColor = IndigoDepth.Shadow, spotColor = IndigoDepth.Shadow)

/** Light that catches the top edge of a raised surface and fades down its sides. */
@Composable
fun Modifier.edgeLight(shape: Shape): Modifier {
    val dark = isDarkSurface()
    val reach = with(LocalDensity.current) { 40.dp.toPx() }
    val brush =
        remember(dark, reach) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (dark) 0.16f else 1f),
                    Color.White.copy(alpha = if (dark) 0.03f else 0.2f),
                ),
                endY = reach,
            )
        }
    return border(1.dp, brush, shape)
}

/**
 * A card that sits above the screen. When it is clickable, it sinks under the finger: the scale and
 * the shadow change in the layer, so a press does not recompose the content.
 */
@Composable
fun RaisedCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    shape: Shape = IndigoDepth.CardShape,
    elevation: Dp = IndigoDepth.CardElevation,
    content: @Composable () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val press = rememberPressProgress(interactions)
    Box(
        modifier
            .graphicsLayer {
                val scale = 1f - 0.02f * press.value
                scaleX = scale
                scaleY = scale
                softShadow(
                    lerp(elevation, minOf(elevation, IndigoDepth.PressedElevation), press.value)
                        .toPx()
                )
                this.shape = shape
                clip = true
            }
            .background(IndigoDepth.card)
            .edgeLight(shape)
            .then(
                if (onClick == null) Modifier
                else
                    Modifier.combinedClickable(
                        interactionSource = interactions,
                        indication = ripple(),
                        onClick = onClick,
                        onLongClick = onLongClick,
                        onLongClickLabel = onLongClickLabel,
                    )
            ),
        propagateMinConstraints = true,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onSurface,
            content = content,
        )
    }
}

/** Rounded rows that belong together. A small gap separates them instead of a divider. */
@Composable
fun RowGroup(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        content()
    }
}

/** One row of a [RowGroup]. The outer corners of the group are rounder than the inner ones. */
@Composable
fun GroupRow(
    index: Int,
    count: Int,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val top = if (index == 0) 16.dp else 5.dp
    val bottom = if (index == count - 1) 16.dp else 5.dp
    RaisedCard(
        onClick = onClick,
        shape = remember(top, bottom) { RoundedCornerShape(top, top, bottom, bottom) },
        elevation = 1.dp,
    ) {
        Row(
            Modifier.fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DepthPreview() {
    IndigoTheme(dynamicColor = false) {
        Surface(color = IndigoDepth.screen) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                RaisedCard(onClick = {}) { Text("Raised card", Modifier.padding(16.dp)) }
                RowGroup { repeat(3) { GroupRow(it, count = 3) { Text("Row ${it + 1}") } } }
            }
        }
    }
}
