package com.codeair.mhe.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

// Menu transitions (Freebuff video, 22-26s: the menu arrives "kitna pyaar
// se transition ke saath", a smooth slide with love). Astryx motion
// tokens: enter medium 300ms, exit fast 125ms. Every popup menu in the
// app uses these wrappers so no menu ever pops in without a transition.
// Material3's own DropdownMenu animation is a bare fast fade; the slide
// below is what makes the menu feel like it glides in from its anchor.
private val MenuEnter = fadeIn(animationSpec = tween(300, easing = FastOutSlowInEasing)) +
    slideInVertically(
        animationSpec = tween(300, easing = FastOutSlowInEasing),
        initialOffsetY = { -it / 4 },
    )
private val MenuExit = fadeOut(animationSpec = tween(125)) +
    slideOutVertically(
        animationSpec = tween(125),
        targetOffsetY = { -it / 4 },
    )

@Composable
private fun AnimatedMenuItems(
    expanded: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    AnimatedVisibility(visible = expanded, enter = MenuEnter, exit = MenuExit) {
        Column { content() }
    }
}

/** Drop-in replacement for [DropdownMenu]: same behaviour, plus the slide + fade. */
@Composable
fun AnimatedDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset.Zero,
    content: @Composable ColumnScope.() -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        offset = offset,
    ) {
        AnimatedMenuItems(expanded, content)
    }
}

/** Drop-in replacement for [ExposedDropdownMenu]: same behaviour, plus the slide + fade. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimatedExposedDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    // ExposedDropdownMenu no longer exists in this Material3 version:
    // a plain DropdownMenu inside the ExposedDropdownMenuBox anchors the
    // same way via menuAnchor() and keeps the slide + fade.
    AnimatedDropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        content = content,
    )
}
