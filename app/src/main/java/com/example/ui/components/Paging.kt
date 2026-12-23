package com.example.ui.components

/** Rows rendered before the user asks for more. */
const val DEFAULT_PAGE_SIZE: Int = 20

/** Upper bound for a single page request. */
const val MAX_PAGE_SIZE: Int = 100

/** Grows a visible-row window by one page, never past [maxRows]. */
fun nextPageCount(currentCount: Int, pageSize: Int = DEFAULT_PAGE_SIZE, maxRows: Int = Int.MAX_VALUE): Int {
    val safePage = pageSize.coerceIn(1, MAX_PAGE_SIZE)
    return (currentCount + safePage).coerceAtMost(maxRows)
}
