package com.example.avenidodentalclinic.ui.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.avenidodentalclinic.domain.model.Tooth
import com.example.avenidodentalclinic.domain.model.ToothStatus

@Composable
fun DentalChartScreen(
    patientId: String,
    // viewModel: DentalChartViewModel = hiltViewModel()
) {
    // For now, local state to demonstrate the UI
    var selectedTooth by remember { mutableStateOf<Tooth?>(null) }
    var teethState by remember { 
        mutableStateOf((1..32).map { Tooth(number = it) }) 
    }
    var showDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Dental Chart", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(16.dp))
        
        LazyVerticalGrid(
            columns = GridCells.Fixed(8),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(teethState) { tooth ->
                ToothItem(
                    tooth = tooth,
                    onClick = {
                        selectedTooth = tooth
                        showDialog = true
                    }
                )
            }
        }
    }

    if (showDialog && selectedTooth != null) {
        ToothStatusDialog(
            tooth = selectedTooth!!,
            onDismiss = { showDialog = false },
            onStatusSelected = { newStatus ->
                teethState = teethState.map { 
                    if (it.number == selectedTooth!!.number) it.copy(status = newStatus) else it 
                }
                showDialog = false
            }
        )
    }
}

@Composable
fun ToothItem(tooth: Tooth, onClick: () -> Unit) {
    val color = when (tooth.status) {
        ToothStatus.HEALTHY -> Color.White
        ToothStatus.CAVITY -> Color.Red
        ToothStatus.FILLED -> Color.Blue
        else -> Color.Gray
    }

    Box(
        modifier = Modifier
            .size(40.dp)
            .background(color)
            .border(1.dp, Color.Black)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text = tooth.number.toString(), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun ToothStatusDialog(
    tooth: Tooth,
    onDismiss: () -> Unit,
    onStatusSelected: (ToothStatus) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tooth #${tooth.number}") },
        text = {
            Column {
                ToothStatus.values().forEach { status ->
                    TextButton(
                        onClick = { onStatusSelected(status) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(status.name)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
