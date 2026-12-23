package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * Placeholders shaped like the content that is about to arrive.
 *
 * These are used while a screen's data is still being read, so the user sees the
 * layout of the screen instead of an empty area or a spinner. Every block is drawn
 * with [SkeletonBox], which uses the app's own surface colours and shimmer.
 */

@Composable
fun HistoryRowSkeleton(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("history_row_skeleton"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SkeletonBox(modifier = Modifier.size(72.dp), cornerRadius = 14.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SkeletonBox(modifier = Modifier.fillMaxWidth(0.6f).height(18.dp), cornerRadius = 8.dp)
                SkeletonBox(modifier = Modifier.fillMaxWidth(0.3f).height(14.dp), cornerRadius = 7.dp)
                SkeletonBox(modifier = Modifier.fillMaxWidth(0.85f).height(14.dp), cornerRadius = 7.dp)
            }
        }
    }
}

@Composable
fun HistoryListSkeleton(
    rows: Int = 6,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .testTag("history_list_skeleton"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(rows) { HistoryRowSkeleton() }
    }
}

@Composable
fun LibraryRowSkeleton(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("library_row_skeleton"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SkeletonBox(modifier = Modifier.size(64.dp), cornerRadius = 16.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SkeletonBox(modifier = Modifier.fillMaxWidth(0.5f).height(18.dp), cornerRadius = 8.dp)
                SkeletonBox(modifier = Modifier.fillMaxWidth(0.75f).height(14.dp), cornerRadius = 7.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonBox(modifier = Modifier.width(72.dp).height(20.dp), cornerRadius = 10.dp)
                    SkeletonBox(modifier = Modifier.width(56.dp).height(20.dp), cornerRadius = 10.dp)
                }
            }
            SkeletonBox(modifier = Modifier.size(40.dp), cornerRadius = 20.dp)
        }
    }
}

@Composable
fun LibraryListSkeleton(
    rows: Int = 8,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("library_list_skeleton"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(rows) { LibraryRowSkeleton() }
    }
}

@Composable
fun AnalysisResultSkeleton(
    lines: Int = 4,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("analysis_result_skeleton"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SkeletonBox(modifier = Modifier.fillMaxWidth(0.55f).height(24.dp), cornerRadius = 10.dp)
            SkeletonBox(modifier = Modifier.fillMaxWidth(0.35f).height(16.dp), cornerRadius = 8.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonBox(modifier = Modifier.width(96.dp).height(28.dp), cornerRadius = 14.dp)
                SkeletonBox(modifier = Modifier.width(80.dp).height(28.dp), cornerRadius = 14.dp)
            }
            repeat(lines) { index ->
                val widthFraction = if (index % 2 == 0) 1f else 0.8f
                SkeletonBox(
                    modifier = Modifier.fillMaxWidth(widthFraction).height(14.dp),
                    cornerRadius = 7.dp
                )
            }
        }
    }
}

@Composable
fun CareLogListSkeleton(
    rows: Int = 4,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(rows) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SkeletonBox(modifier = Modifier.size(36.dp), cornerRadius = 18.dp)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SkeletonBox(modifier = Modifier.fillMaxWidth(0.45f).height(16.dp), cornerRadius = 8.dp)
                        SkeletonBox(modifier = Modifier.fillMaxWidth(0.25f).height(12.dp), cornerRadius = 6.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun LoadMoreRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        TextButton(
            onClick = onClick,
            modifier = Modifier.testTag("load_more_button")
        ) {
            Text(text = label)
        }
    }
}
