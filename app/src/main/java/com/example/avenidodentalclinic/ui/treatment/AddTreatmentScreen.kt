package com.example.avenidodentalclinic.ui.treatment

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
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
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme

    val parsedPrice = price.toDoubleOrNull()
    val priceError = price.isNotBlank() && (parsedPrice == null || parsedPrice < 0.0)
    val isValid = name.isNotBlank() && parsedPrice != null && parsedPrice >= 0.0

    Scaffold(
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Add Treatment", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colorScheme.background)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Treatment Name *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            OutlinedTextField(
                value = price,
                onValueChange = { price = it },
                label = { Text("Standard Price (₱) *") },
                isError = priceError,
                supportingText = if (priceError) { { Text("Enter a valid non-negative price") } } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            OutlinedTextField(
                value = duration,
                onValueChange = { duration = it },
                label = { Text("Estimated Duration") },
                placeholder = { Text("e.g., 30 mins") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Button(
                onClick = {
                    val treatment = Treatment(
                        name = name.trim(),
                        description = description.trim(),
                        standardPrice = parsedPrice ?: 0.0,
                        estimatedDuration = duration.trim()
                    )
                    viewModel.addTreatment(treatment)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                enabled = state !is Resource.Loading && isValid
            ) {
                if (state is Resource.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = colorScheme.onPrimary, strokeWidth = 2.5.dp)
                } else {
                    Text("Save Treatment", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    LaunchedEffect(state) {
        if (state is Resource.Success) {
            Toast.makeText(context, state.message ?: "Treatment added.", Toast.LENGTH_SHORT).show()
            viewModel.resetOperationState()
            onSuccess()
        } else if (state is Resource.Error) {
            Toast.makeText(context, (state as Resource.Error).message ?: "Failed to add treatment.", Toast.LENGTH_SHORT).show()
            viewModel.resetOperationState()
        }
    }
}
