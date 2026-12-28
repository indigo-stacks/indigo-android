package com.example.indigo.components

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** Single choice between a few short labels. The raised thumb slides to the selected one. */
@Composable
fun SlidingSegments(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val haptics = LocalHapticFeedback.current
    val position by
        animateFloatAsState(
            selected.toFloat(),
            spring(dampingRatio = 0.85f, stiffness = 500f),
            label = "segment",
        )
    val scheme = MaterialTheme.colorScheme
    // Raised surfaces are lighter than what they sit on, in both themes.
    val dark = isDarkSurface()
    val thumb = if (dark) scheme.secondaryContainer else IndigoDepth.card
    val onThumb = if (dark) scheme.onSecondaryContainer else scheme.onSurface
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    Box(
        modifier
            .heightIn(min = 48.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .background(scheme.surfaceContainerHighest, CircleShape),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.matchParentSize().padding(4.dp)) {
            Box(
                Modifier.fillMaxWidth(1f / labels.size)
                    .fillMaxHeight()
                    .graphicsLayer {
                        translationX = position * size.width * direction
                        softShadow(3.dp.toPx())
                        shape = CircleShape
                        clip = true
                    }
                    .background(thumb)
                    .edgeLight(CircleShape)
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(4.dp).selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            labels.forEachIndexed { index, label ->
                val chosen = index == selected
                val color by
                    animateColorAsState(
                        if (chosen) onThumb else scheme.onSurfaceVariant,
                        label = "segment label",
                    )
                Box(
                    Modifier.weight(1f)
                        .clip(CircleShape)
                        .selectable(
                            selected = chosen,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = enabled,
                            role = Role.RadioButton,
                            onClick = {
                                if (!chosen)
                                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                onSelect(index)
                            },
                        )
                        .heightIn(min = 40.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        color = color,
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SlidingSegmentsPreview() {
    IndigoTheme(dynamicColor = false) {
        Surface {
            var selected by remember { mutableIntStateOf(0) }
            SlidingSegments(
                listOf("Day", "Week"),
                selected,
                { selected = it },
                Modifier.padding(16.dp),
            )
        }
    }
}
