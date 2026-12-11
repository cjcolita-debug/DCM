package com.example.avenidodentalclinic.ui.billing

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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.avenidodentalclinic.domain.model.Invoice
import com.example.avenidodentalclinic.domain.model.PaymentStatus
import com.example.avenidodentalclinic.ui.patient.PatientViewModel
import com.example.avenidodentalclinic.ui.treatment.TreatmentViewModel
import com.example.avenidodentalclinic.util.Resource
import com.example.avenidodentalclinic.util.ValidationUtils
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
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme

    var selectedPatientId by remember { mutableStateOf(patientId ?: "") }
    var selectedPatientName by remember { mutableStateOf("") }
    var selectedTreatmentId by remember { mutableStateOf("") }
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

    val amountVal = amount.toDoubleOrNull() ?: 0.0
    val discountVal = discount.toDoubleOrNull() ?: 0.0
    val total = ValidationUtils.calculateNetTotal(amountVal, discountVal)

    val amountError = amount.isNotBlank() && (amount.toDoubleOrNull() == null || amountVal <= 0.0)
    val discountError = discount.isNotBlank() && (discount.toDoubleOrNull() == null || discountVal < 0.0 || discountVal > amountVal)
    val isFormValid = selectedPatientId.isNotBlank() &&
        selectedTreatmentName.isNotBlank() &&
        amountVal > 0.0 &&
        !amountError &&
        !discountError

    Scaffold(
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Create Invoice", fontWeight = FontWeight.Bold) },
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
            // Patient Selection
            ExposedDropdownMenuBox(
                expanded = patientExpanded,
                onExpandedChange = { patientExpanded = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedPatientName,
                    onValueChange = {},
                    label = { Text("Select Patient *") },
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = patientExpanded) },
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                ExposedDropdownMenu(
                    expanded = patientExpanded,
                    onDismissRequest = { patientExpanded = false }
                ) {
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
            ExposedDropdownMenuBox(
                expanded = treatmentExpanded,
                onExpandedChange = { treatmentExpanded = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedTreatmentName,
                    onValueChange = {},
                    label = { Text("Select Treatment *") },
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = treatmentExpanded) },
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                ExposedDropdownMenu(
                    expanded = treatmentExpanded,
                    onDismissRequest = { treatmentExpanded = false }
                ) {
                    treatments.sortedBy { it.name.lowercase() }.forEach { treatment ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(treatment.name)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        ValidationUtils.formatCurrency(treatment.standardPrice),
                                        color = colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            },
                            onClick = {
                                selectedTreatmentId = treatment.id
                                selectedTreatmentName = treatment.name
                                amount = treatment.standardPrice.toString()
                                treatmentExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = { Text("Amount (₱) *") },
                isError = amountError,
                supportingText = if (amountError) { { Text("Enter an amount greater than 0") } } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            OutlinedTextField(
                value = discount,
                onValueChange = { discount = it },
                label = { Text("Discount (₱)") },
                isError = discountError,
                supportingText = if (discountError) { { Text("Discount must be between 0 and the amount") } } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = colorScheme.primaryContainer),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Total Payable",
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onPrimaryContainer
                    )
                    Text(
                        ValidationUtils.formatCurrency(total),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onPrimaryContainer
                    )
                }
            }

            Button(
                onClick = {
                    val invoice = Invoice(
                        patientId = selectedPatientId,
                        patientName = selectedPatientName,
                        treatmentId = selectedTreatmentId,
                        treatmentName = selectedTreatmentName,
                        amount = amountVal,
                        discount = discountVal,
                        total = total,
                        balance = total,
                        status = if (total <= 0.0) PaymentStatus.PAID.name else PaymentStatus.UNPAID.name,
                        date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                    )
                    viewModel.createInvoice(invoice)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                enabled = state !is Resource.Loading && isFormValid
            ) {
                if (state is Resource.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = colorScheme.onPrimary, strokeWidth = 2.5.dp)
                } else {
                    Text("Create Invoice", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    LaunchedEffect(state) {
        if (state is Resource.Success) {
            Toast.makeText(context, state.message ?: "Invoice created.", Toast.LENGTH_SHORT).show()
            viewModel.resetOperationState()
            onSuccess()
        } else if (state is Resource.Error) {
            Toast.makeText(context, (state as Resource.Error).message ?: "Failed to create invoice.", Toast.LENGTH_SHORT).show()
            viewModel.resetOperationState()
        }
    }
}
