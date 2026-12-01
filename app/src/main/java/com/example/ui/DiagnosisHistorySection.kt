package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.DiagnosisHistoryItem
import com.example.data.DiagnosisHistoryStore
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Past diagnoses saved on the phone. Tap a card to open it, trash icon to delete. */
@Composable
fun DiagnosisHistorySection(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember { DiagnosisHistoryStore.get(context) }
    val items by store.items.collectAsState()
    val scope = rememberCoroutineScope()
    var expandedId by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<DiagnosisHistoryItem?>(null) }
    val dateFormat = remember { SimpleDateFormat("d MMM yyyy - HH:mm", Locale.getDefault()) }

    if (items.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "سجل التشخيصات (${items.size})",
            style = MaterialTheme.typography.titleMedium
        )
        items.forEach { item ->
            val expanded = expandedId == item.id
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expandedId = if (expanded) null else item.id }
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (item.photoPath != null) {
                            AsyncImage(
                                model = File(item.photoPath),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.issueTitle,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = dateFormat.format(Date(item.createdAtMillis)) +
                                    if (item.severityLevel.isNotBlank()) " - ${item.severityLevel}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { pendingDelete = item }) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "حذف"
                            )
                        }
                    }
                    if (expanded) {
                        Text(
                            text = item.probableCause,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (item.treatmentSteps.isNotEmpty()) {
                            Text(
                                text = "خطوات العلاج",
                                style = MaterialTheme.typography.titleSmall
                            )
                            item.treatmentSteps.forEachIndexed { index, step ->
                                Text(
                                    text = "${index + 1}. $step",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                        if (item.preventionTip.isNotBlank()) {
                            Text(
                                text = "للوقاية: ${item.preventionTip}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("حذف التشخيص؟") },
            text = { Text("هيتمسح التشخيص والصورة من السجل.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    if (expandedId == target.id) expandedId = null
                    scope.launch { store.delete(target.id) }
                }) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("إلغاء") }
            }
        )
    }
}
