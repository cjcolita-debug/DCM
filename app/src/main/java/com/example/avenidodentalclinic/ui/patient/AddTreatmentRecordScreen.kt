package com.example.avenidodentalclinic.ui.patient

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
import com.example.avenidodentalclinic.domain.model.Patient
import com.example.avenidodentalclinic.domain.model.TreatmentRecord
import com.example.avenidodentalclinic.ui.theme.StatusPaidGreen
import com.example.avenidodentalclinic.ui.theme.StatusPartialAmber
import com.example.avenidodentalclinic.ui.treatment.TreatmentViewModel
import com.example.avenidodentalclinic.util.DentalChartMapper
import com.example.avenidodentalclinic.util.Resource
import com.example.avenidodentalclinic.util.ValidationUtils
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTreatmentRecordScreen(
    patient: Patient,
    defaultDentistName: String = "",
    onSuccess: () -> Unit,
    onBack: () -> Unit,
    treatmentViewModel: TreatmentViewModel = hiltViewModel(),
    detailViewModel: PatientProfileViewModel = hiltViewModel()
) {
    val treatments by treatmentViewModel.treatments.collectAsState()
    val state by detailViewModel.operationState.collectAsState()
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme

    var selectedTreatmentId by remember { mutableStateOf("") }
    var selectedTreatmentName by remember { mutableStateOf("") }
    var toothNumber by remember { mutableStateOf("") }
    var dentistName by remember { mutableStateOf(defaultDentistName) }
    var diagnosis by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    var originalPrice by remember { mutableStateOf("") }
    var discount by remember { mutableStateOf("0") }
    var amountPaid by remember { mutableStateOf("0") }
    var paymentMethod by remember { mutableStateOf("Cash") }

    var treatmentExpanded by remember { mutableStateOf(false) }
    var methodExpanded by remember { mutableStateOf(false) }
    val paymentMethods = listOf("Cash", "GCash", "Card", "Bank Transfer")

    val priceVal = originalPrice.toDoubleOrNull() ?: 0.0
    val discountVal = discount.toDoubleOrNull() ?: 0.0
    val paidVal = amountPaid.toDoubleOrNull() ?: 0.0

    val totalPrice = remember(priceVal, discountVal) {
        ValidationUtils.calculateNetTotal(priceVal, discountVal)
    }

    val balance = remember(totalPrice, paidVal) {
        ValidationUtils.calculateBalance(totalPrice, paidVal)
    }

    val status = remember(totalPrice, paidVal) {
        ValidationUtils.toDisplayPaymentStatus(
            ValidationUtils.determinePaymentStatus(totalPrice, paidVal)
        )
    }

    val toothInt = toothNumber.toIntOrNull()
    val toothError = toothNumber.isNotBlank() && (toothInt == null || !DentalChartMapper.isValidFdiNumber(toothInt))
    val priceError = originalPrice.isNotBlank() && (originalPrice.toDoubleOrNull() == null || priceVal < 0.0)
    val discountError = discount.isNotBlank() && (discount.toDoubleOrNull() == null || discountVal < 0.0 || discountVal > priceVal)
    val paidError = amountPaid.isNotBlank() && (amountPaid.toDoubleOrNull() == null || paidVal < 0.0 || paidVal > totalPrice)

    val isFormValid = selectedTreatmentName.isNotBlank() &&
        originalPrice.isNotBlank() &&
        !toothError && !priceError && !discountError && !paidError

    Scaffold(
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Add Treatment Record", fontWeight = FontWeight.Bold) },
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = colorScheme.primaryContainer.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Patient", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                    Text(patient.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
                }
            }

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
                                originalPrice = treatment.standardPrice.toString()
                                treatmentExpanded = false
                            }
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = toothNumber,
                    onValueChange = { toothNumber = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Tooth # (FDI)") },
                    placeholder = { Text("e.g. 36") },
                    isError = toothError,
                    supportingText = if (toothError) { { Text("Enter valid FDI # (11-48, 51-85)") } } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = dentistName,
                    onValueChange = { dentistName = it },
                    label = { Text("Dentist") },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            OutlinedTextField(
                value = diagnosis,
                onValueChange = { diagnosis = it },
                label = { Text("Diagnosis") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Clinical Notes") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                shape = RoundedCornerShape(14.dp)
            )

            HorizontalDivider()
            Text(
                "Billing Information",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colorScheme.primary
            )

            OutlinedTextField(
                value = originalPrice,
                onValueChange = { originalPrice = it },
                label = { Text("Price (₱) *") },
                isError = priceError,
                supportingText = if (priceError) { { Text("Enter a valid non-negative price") } } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = discount,
                    onValueChange = { discount = it },
                    label = { Text("Discount (₱)") },
                    isError = discountError,
                    supportingText = if (discountError) { { Text("Cannot exceed price") } } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = amountPaid,
                    onValueChange = { amountPaid = it },
                    label = { Text("Initial Payment (₱)") },
                    isError = paidError,
                    supportingText = if (paidError) { { Text("Cannot exceed total") } } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            if (paidVal > 0.0) {
                ExposedDropdownMenuBox(
                    expanded = methodExpanded,
                    onExpandedChange = { methodExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = paymentMethod,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Payment Method") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = methodExpanded) },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = methodExpanded,
                        onDismissRequest = { methodExpanded = false }
                    ) {
                        paymentMethods.forEach { method ->
                            DropdownMenuItem(
                                text = { Text(method) },
                                onClick = {
                                    paymentMethod = method
                                    methodExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Net Total:", color = colorScheme.onSurfaceVariant)
                        Text(ValidationUtils.formatCurrency(totalPrice), fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Balance:", color = colorScheme.onSurfaceVariant)
                        Text(
                            ValidationUtils.formatCurrency(balance),
                            color = if (balance > 0) colorScheme.error else StatusPaidGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Status:", color = colorScheme.onSurfaceVariant)
                        Text(
                            status,
                            color = when (status) {
                                "Paid" -> StatusPaidGreen
                                "Partially Paid" -> StatusPartialAmber
                                else -> colorScheme.error
                            },
                            fontWeight = FontWeight.Bold
                        )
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
                        toothNumber = toothInt,
                        dentistName = dentistName.trim(),
                        diagnosis = diagnosis.trim(),
                        notes = notes.trim(),
                        cost = totalPrice,
                        originalPrice = priceVal,
                        discount = discountVal,
                        amountPaid = paidVal,
                        balance = balance,
                        status = status,
                        date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                    )
                    detailViewModel.addTreatmentRecord(record, paymentMethod)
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
                    Text("Save Treatment Record", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    LaunchedEffect(state) {
        if (state is Resource.Success) {
            Toast.makeText(context, state.message ?: "Treatment record saved.", Toast.LENGTH_SHORT).show()
            detailViewModel.resetOperationState()
            onSuccess()
        } else if (state is Resource.Error) {
            Toast.makeText(context, (state as Resource.Error).message ?: "Failed to save record.", Toast.LENGTH_SHORT).show()
            detailViewModel.resetOperationState()
        }
    }
}
