package com.example.avenidodentalclinic.ui.billing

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
import com.example.avenidodentalclinic.domain.model.Invoice
import com.example.avenidodentalclinic.domain.model.PaymentStatus
import com.example.avenidodentalclinic.ui.patient.PatientViewModel
import com.example.avenidodentalclinic.ui.treatment.TreatmentViewModel
import com.example.avenidodentalclinic.util.Resource
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddInvoiceScreen(
    onSuccess: () -> Unit,
    onBack: () -> Unit,
    patientId: String? = null,
    viewModel: BillingViewModel = hiltViewModel(),
    patientViewModel: PatientViewModel = hiltViewModel(),
    treatmentViewModel: TreatmentViewModel = hiltViewModel()
) {
    val patients by patientViewModel.patients.collectAsState()
    val treatments by treatmentViewModel.treatments.collectAsState()
    val state by viewModel.operationState.collectAsState()

    var selectedPatientId by remember { mutableStateOf(patientId ?: "") }
    var selectedPatientName by remember { mutableStateOf("") }
    var selectedTreatmentName by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var discount by remember { mutableStateOf("0") }
    
    var patientExpanded by remember { mutableStateOf(false) }
    var treatmentExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(patients, selectedPatientId) {
        if (selectedPatientId.isNotEmpty() && selectedPatientName.isEmpty()) {
            patients.find { it.id == selectedPatientId }?.let {
                selectedPatientName = it.fullName
            }
        }
    }

    val total = (amount.toDoubleOrNull() ?: 0.0) - (discount.toDoubleOrNull() ?: 0.0)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create Invoice") },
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
            // Patient Selection
            Box {
                OutlinedTextField(
                    value = selectedPatientName,
                    onValueChange = {},
                    label = { Text("Select Patient") },
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = { Icon(Icons.Default.ArrowDropDown, null) }
                )
                Box(modifier = Modifier.matchParentSize().clickable { patientExpanded = true })
                DropdownMenu(expanded = patientExpanded, onDismissRequest = { patientExpanded = false }) {
                    patients.forEach { patient ->
                        DropdownMenuItem(
                            text = { Text(patient.fullName) },
                            onClick = {
                                selectedPatientId = patient.id
                                selectedPatientName = patient.fullName
                                patientExpanded = false
                            }
                        )
                    }
                }
            }

            // Treatment Selection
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
                                selectedTreatmentName = treatment.name
                                amount = treatment.standardPrice.toString()
                                treatmentExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = discount, onValueChange = { discount = it }, label = { Text("Discount") }, modifier = Modifier.fillMaxWidth())

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total Payable:", style = MaterialTheme.typography.titleMedium)
                    Text("₱${String.format("%.2f", total)}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }

            Button(
                onClick = {
                    val invoice = Invoice(
                        patientId = selectedPatientId,
                        patientName = selectedPatientName,
                        treatmentId = treatments.find { it.name == selectedTreatmentName }?.id ?: "",
                        treatmentName = selectedTreatmentName,
                        amount = amount.toDoubleOrNull() ?: 0.0,
                        discount = discount.toDoubleOrNull() ?: 0.0,
                        total = total,
                        balance = total,
                        status = PaymentStatus.UNPAID.name,
                        date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                    )
                    viewModel.createInvoice(invoice)
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = state !is Resource.Loading && selectedPatientId.isNotEmpty()
            ) {
                if (state is Resource.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                } else {
                    Text("Create Invoice")
                }
            }
        }
    }

    LaunchedEffect(state) {
        if (state is Resource.Success && selectedPatientId.isNotEmpty()) {
            onSuccess()
        }
    }
}
