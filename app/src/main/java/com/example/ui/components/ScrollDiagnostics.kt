package com.example.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import com.example.logging.AppLog
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Diagnostic scroll states: log screen entry and scroll start/stop with
 * position only (index/offset). Never logs coordinates or user content.
 * Throttled so a long fling cannot flood the log or jank the UI.
 */
@Composable
fun rememberLoggedLazyListState(screen: String): LazyListState {
    val state = rememberLazyListState()
    LaunchedEffect(screen) {
        AppLog.log("pantalla", "$screen visible")
        var wasScrolling = false
        snapshotFlow {
            Triple(state.isScrollInProgress, state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset)
        }.distinctUntilChanged().collect { (scrolling, index, offset) ->
            if (scrolling && !wasScrolling) {
                AppLog.logThrottled("scroll_$screen", 3_000L, "scroll", "$screen inicio indice=$index desplazamiento=$offset")
            } else if (!scrolling && wasScrolling) {
                AppLog.log(
                    "scroll",
                    "$screen fin indice=$index desplazamiento=$offset " +
                        "puedeSubir=${state.canScrollBackward} puedeBajar=${state.canScrollForward} " +
                        "items=${state.layoutInfo.totalItemsCount}"
                )
            }
            wasScrolling = scrolling
        }
    }
    return state
}

@Composable
fun rememberLoggedScrollState(screen: String): ScrollState {
    val state = rememberScrollState()
    LaunchedEffect(screen) {
        AppLog.log("pantalla", "$screen visible")
        var wasScrolling = false
        snapshotFlow { state.isScrollInProgress to state.value }
            .distinctUntilChanged().collect { (scrolling, value) ->
                if (scrolling && !wasScrolling) {
                    AppLog.logThrottled("scroll_$screen", 3_000L, "scroll", "$screen inicio desplazamiento=$value")
                } else if (!scrolling && wasScrolling) {
                    AppLog.log(
                        "scroll",
                        "$screen fin desplazamiento=$value maximo=${state.maxValue} " +
                            "puedeSubir=${state.canScrollBackward} puedeBajar=${state.canScrollForward}"
                    )
                }
                wasScrolling = scrolling
            }
    }
    return state
}
