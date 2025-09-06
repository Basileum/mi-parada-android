package com.baztech.mi_parada_android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.baztech.mi_parada_android.R
import com.baztech.mi_parada_android.models.BusLine
import com.baztech.mi_parada_android.utils.Logger
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext

/**
 * Dialog to select which bus lines to save as favorites
 */
@Composable
fun LineSelectionDialog(
    lines: List<String>,
    busLines: List<BusLine>?,
    busStopName: String,
    onDismiss: () -> Unit,
    onLinesSelected: (List<String>) -> Unit
) {
    var selectedLines by remember { mutableStateOf(mutableSetOf<String>()) }
    val context = LocalContext.current
    
    Logger.info("LineSelectionDialog: Showing dialog with ${lines.size} lines: $lines for bus stop: $busStopName", Logger.CATEGORY_MAP)
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.select_bus_lines),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = "Select the bus line(s) you want to save as favorite(s) for the bus stop \"$busStopName\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                
                LazyColumn(
                    modifier = Modifier.heightIn(max = 300.dp)
                ) {
                    items(lines) { line ->
                        LineSelectionItem(
                            line = line,
                            busLines = busLines,
                            isSelected = selectedLines.contains(line),
                            onSelectionChanged = { isSelected ->
                                if (isSelected) {
                                    // Limit to maximum 2 lines
                                    if (selectedLines.size < 2) {
                                        selectedLines = selectedLines.toMutableSet().apply { add(line) }
                                    } else {
                                        Toast.makeText(context, "You can select maximum 2 lines", Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    // Prevent deselecting if it's the last selected line
                                    if (selectedLines.size > 1) {
                                        selectedLines = selectedLines.toMutableSet().apply { remove(line) }
                                    } else {
                                        // Show toast message
                                        Toast.makeText(context, "You must select at least one line", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { 
                    Logger.info("LineSelectionDialog: User confirmed selection: ${selectedLines.toList()}", Logger.CATEGORY_MAP)
                    Toast.makeText(context, "Selected ${selectedLines.size} line(s)", Toast.LENGTH_SHORT).show()
                    onLinesSelected(selectedLines.toList()) 
                },
                enabled = selectedLines.isNotEmpty()
            ) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
private fun LineSelectionItem(
    line: String,
    busLines: List<BusLine>?,
    isSelected: Boolean,
    onSelectionChanged: (Boolean) -> Unit
) {
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelectionChanged(!isSelected) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = isSelected,
            onCheckedChange = onSelectionChanged,
            enabled = true // Always enabled, but we control the logic
        )
        
        Spacer(modifier = Modifier.width(12.dp))
        
        BusLineBadge(
            lineNumber = line,
            busLines = busLines
        )
    }
}
