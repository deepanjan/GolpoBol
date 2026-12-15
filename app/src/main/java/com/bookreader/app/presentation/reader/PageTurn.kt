package com.bookreader.app.presentation.reader

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch

/**
 * Horizontal drag turns the page.
 *
 * The page lifts and tilts slightly while the finger is down, then snaps to the
 * next or previous screenful of text - the same feel as sliding a leaf of paper.
 *
 * Comic books / illustrated books pass [onSwipeNext] and [onSwipePrevious]:
 * there every chapter is a single page, so the swipe turns the page instead of
 * scrolling.
 */
@Composable
fun Modifier.pageTurn(
    listState: LazyListState,
    enabled: Boolean = true,
    onSwipeNext: (() -> Unit)? = null,
    onSwipePrevious: (() -> Unit)? = null,
): Modifier {
    val scope = rememberCoroutineScope()
    var offset by remember { mutableStateOf(0f) }

    // The callbacks are usually new lambdas on every recomposition. Keeping the
    // latest one in a state means the pointer input does not have to be restarted
    // (a restart would re-detect the running gesture and turn several pages).
    val latestNext by rememberUpdatedState(onSwipeNext)
    val latestPrevious by rememberUpdatedState(onSwipePrevious)

    return this
        .graphicsLayer {
            val fraction = if (size.width > 0f) {
                (offset / size.width).coerceIn(-1f, 1f)
            } else {
                0f
            }
            rotationY = fraction * 9f
            cameraDistance = 14f * density
        }
        .pointerInput(enabled, listState) {
            if (!enabled) return@pointerInput

            detectHorizontalDragGestures(
                onDragStart = { offset = 0f },
                onHorizontalDrag = { _, dragAmount ->
                    offset += dragAmount
                },
                onDragEnd = {
                    val threshold = size.width * 0.20f
                    val pageHeight = listState.layoutInfo.viewportSize.height.toFloat()
                    when {
                        offset < -threshold -> {
                            if (latestNext != null) {
                                latestNext?.invoke()
                            } else {
                                scope.launch { listState.animateScrollBy(-pageHeight) }
                            }
                        }
                        offset > threshold -> {
                            if (latestPrevious != null) {
                                latestPrevious?.invoke()
                            } else {
                                scope.launch { listState.animateScrollBy(pageHeight) }
                            }
                        }
                    }
                    offset = 0f
                },
                onDragCancel = { offset = 0f },
            )
        }
}
