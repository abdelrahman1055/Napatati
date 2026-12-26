package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/** How long a text input settles before the work it triggers runs. */
const val TEXT_INPUT_DEBOUNCE_MILLIS: Long = 300L

/**
 * Returns [value] only after it has stopped changing for [delayMillis].
 *
 * The first value is returned immediately, so nothing waits on the initial frame.
 * Every change restarts the timer and cancels the pending work of the previous value,
 * which is what keeps a per-keystroke search from doing the same pass over and over.
 */
@Composable
fun <T> rememberDebouncedValue(
    value: T,
    delayMillis: Long = TEXT_INPUT_DEBOUNCE_MILLIS
): T {
    var debounced by remember { mutableStateOf(value) }
    LaunchedEffect(value, delayMillis) {
        if (debounced == value) return@LaunchedEffect
        delay(delayMillis)
        debounced = value
    }
    return debounced
}
