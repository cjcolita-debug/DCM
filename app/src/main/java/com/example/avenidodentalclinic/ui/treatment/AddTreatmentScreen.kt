package com.example.avenidodentalclinic.ui.treatment

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.avenidodentalclinic.domain.model.Treatment
import com.example.avenidodentalclinic.util.Resource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTreatmentScreen(
    onSuccess: () -> Unit,
    onBack: () -> Unit,
    viewModel: TreatmentViewModel = hiltViewModel()
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("") }

    val state by viewModel.operationState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Treatment") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Treatment Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Standard Price") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("Estimated Duration") }, modifier = Modifier.fillMaxWidth())

            Button(
                onClick = {
                    val treatment = Treatment(
                        name = name,
                        description = description,
                        standardPrice = price.toDoubleOrNull() ?: 0.0,
                        estimatedDuration = duration
                    )
                    viewModel.addTreatment(treatment)
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = state !is Resource.Loading && name.isNotEmpty()
            ) {
                if (state is Resource.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                } else {
                    Text("Save Treatment")
                }
            }
        }
    }

    LaunchedEffect(state) {
        if (state is Resource.Success && name.isNotEmpty()) {
            onSuccess()
        }
    }
}
