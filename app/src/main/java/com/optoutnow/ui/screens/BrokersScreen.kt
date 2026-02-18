package com.optoutnow.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Pending
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.optoutnow.data.model.OptOutRecord
import com.optoutnow.data.model.OptOutStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrokersScreen(
    onBack: () -> Unit,
    viewModel: BrokersViewModel = hiltViewModel()
) {
    val records by viewModel.records.collectAsState()
    val filter by viewModel.filter.collectAsState()
    val search by viewModel.search.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Data Brokers", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Search bar
            OutlinedTextField(
                value = search,
                onValueChange = { viewModel.setSearch(it) },
                placeholder = { Text("Search brokers…") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                singleLine = true,
                shape = MaterialTheme.shapes.large
            )

            // Filter chips
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                BrokerFilter.entries.forEachIndexed { index, f ->
                    SegmentedButton(
                        selected = filter == f,
                        onClick = { viewModel.setFilter(f) },
                        shape = SegmentedButtonDefaults.itemShape(index, BrokerFilter.entries.size)
                    ) {
                        Text(f.name.lowercase().replaceFirstChar { it.uppercase() })
                    }
                }
            }

            // Count
            Text(
                text = "${records.size} brokers",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )

            // List
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(records, key = { it.brokerId }) { record ->
                    BrokerListItem(record)
                }
            }
        }
    }
}

@Composable
private fun BrokerListItem(record: OptOutRecord) {
    val (icon, color, label) = when (record.status) {
        OptOutStatus.COMPLETED -> Triple(
            Icons.Default.CheckCircle,
            MaterialTheme.colorScheme.secondary,
            "Removed"
        )
        OptOutStatus.PENDING, OptOutStatus.SUBMITTED -> Triple(
            Icons.Default.Pending,
            MaterialTheme.colorScheme.primary,
            "Pending"
        )
        OptOutStatus.FAILED -> Triple(
            Icons.Default.Warning,
            MaterialTheme.colorScheme.error,
            "Failed"
        )
        OptOutStatus.MANUAL_REQUIRED -> Triple(
            Icons.Default.HelpOutline,
            MaterialTheme.colorScheme.tertiary,
            "Manual"
        )
    }

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(28.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(record.brokerName, fontWeight = FontWeight.SemiBold)
                Text(
                    text = record.method.ifBlank { "url" }.replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AssistChip(
                onClick = {},
                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = color.copy(alpha = 0.12f),
                    labelColor = color
                )
            )
        }
    }
}
