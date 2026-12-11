package com.example.avenidodentalclinic.ui.patient

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.avenidodentalclinic.domain.model.Patient
import com.example.avenidodentalclinic.domain.model.TreatmentRecord
import com.example.avenidodentalclinic.ui.treatment.TreatmentViewModel
import com.example.avenidodentalclinic.util.Resource
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTreatmentRecordScreen(
    patient: Patient,
    onSuccess: () -> Unit,
    onBack: () -> Unit,
    treatmentViewModel: TreatmentViewModel = hiltViewModel(),
    detailViewModel: PatientProfileViewModel = hiltViewModel()
) {
    val treatments by treatmentViewModel.treatments.collectAsState()
    val state by detailViewModel.operationState.collectAsState()

    var selectedTreatmentId by remember { mutableStateOf("") }
    var selectedTreatmentName by remember { mutableStateOf("") }
    var toothNumber by remember { mutableStateOf("") }
    var diagnosis by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    
    var originalPrice by remember { mutableStateOf("") }
    var discount by remember { mutableStateOf("0") }
    var amountPaid by remember { mutableStateOf("0") }
    
    var treatmentExpanded by remember { mutableStateOf(false) }

    val totalPrice = remember(originalPrice, discount) {
        val priceVal = originalPrice.toDoubleOrNull() ?: 0.0
        val discountVal = discount.toDoubleOrNull() ?: 0.0
        (priceVal - discountVal).coerceAtLeast(0.0)
    }

    val balance = remember(totalPrice, amountPaid) {
        val paidVal = amountPaid.toDoubleOrNull() ?: 0.0
        (totalPrice - paidVal).coerceAtLeast(0.0)
    }

    val status = remember(totalPrice, amountPaid, balance) {
        val paidVal = amountPaid.toDoubleOrNull() ?: 0.0
        when {
            paidVal >= totalPrice && totalPrice > 0 -> "Paid"
            paidVal > 0 -> "Partially Paid"
            else -> "Unpaid"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Treatment Record") },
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
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Patient: ${patient.fullName}", style = MaterialTheme.typography.titleMedium)

            Box {
                OutlinedTextField(
                    value = selectedTreatmentName,
                    onValueChange = {},
                    label = { Text("Select Treatment") },
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = { Icon(Icons.Default.ArrowDropDown, null) }
                )
                Box(modifier = Modifier.matchParentSize().clickable { treatmentExpanded = true })
                DropdownMenu(expanded = treatmentExpanded, onDismissRequest = { treatmentExpanded = false }) {
                    treatments.forEach { treatment ->
                        DropdownMenuItem(
                            text = { Text(treatment.name) },
                            onClick = {
                                selectedTreatmentId = treatment.id
                                selectedTreatmentName = treatment.name
                                originalPrice = treatment.standardPrice.toString()
                                treatmentExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(value = toothNumber, onValueChange = { toothNumber = it }, label = { Text("Tooth Number (Optional)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = diagnosis, onValueChange = { diagnosis = it }, label = { Text("Diagnosis") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
            
            HorizontalDivider()
            Text("Billing Information", style = MaterialTheme.typography.titleSmall)

            OutlinedTextField(value = originalPrice, onValueChange = { originalPrice = it }, label = { Text("Original Price") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = discount, onValueChange = { discount = it }, label = { Text("Discount") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = amountPaid, onValueChange = { amountPaid = it }, label = { Text("Amount Paid") }, modifier = Modifier.fillMaxWidth())

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Price:")
                        Text("₱${String.format("%.2f", totalPrice)}", fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Balance:")
                        Text("₱${String.format("%.2f", balance)}", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Status:")
                        Text(status, color = if (status == "Paid") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Button(
                onClick = {
                    val record = TreatmentRecord(
                        patientId = patient.id,
                        patientName = patient.fullName,
                        treatmentId = selectedTreatmentId,
                        treatmentName = selectedTreatmentName,
                        toothNumber = toothNumber.toIntOrNull(),
                        diagnosis = diagnosis,
                        notes = notes,
                        cost = totalPrice,
                        originalPrice = originalPrice.toDoubleOrNull() ?: 0.0,
                        discount = discount.toDoubleOrNull() ?: 0.0,
                        amountPaid = amountPaid.toDoubleOrNull() ?: 0.0,
                        balance = balance,
                        status = status,
                        date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                    )
                    detailViewModel.addTreatmentRecord(record)
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = state !is Resource.Loading && selectedTreatmentName.isNotEmpty() && originalPrice.isNotEmpty()
            ) {
                if (state is Resource.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                } else {
                    Text("Save Record")
                }
            }
        }
    }

    LaunchedEffect(state) {
        if (state is Resource.Success && selectedTreatmentName.isNotEmpty()) {
            onSuccess()
        }
    }
}
