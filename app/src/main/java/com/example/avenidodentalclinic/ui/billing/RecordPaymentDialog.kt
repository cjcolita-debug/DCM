package com.example.avenidodentalclinic.ui.billing

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.avenidodentalclinic.domain.model.Invoice
import com.example.avenidodentalclinic.domain.model.Payment
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordPaymentDialog(
    invoice: Invoice,
    recordedBy: String,
    operationState: com.example.avenidodentalclinic.util.Resource<Unit> = com.example.avenidodentalclinic.util.Resource.Idle(),
    onDismiss: () -> Unit,
    onConfirm: (Payment) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("Cash") }
    var reference by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var showReceipt by remember { mutableStateOf(false) }
    var lastPayment by remember { mutableStateOf<Payment?>(null) }
    
    val methods = listOf("Cash", "GCash", "Card", "Bank Transfer")

    val paymentAmount = amount.toDoubleOrNull() ?: 0.0
    val isValidAmount = paymentAmount > 0 && paymentAmount <= invoice.balance
    val errorText = when {
        amount.isNotEmpty() && amount.toDoubleOrNull() == null -> "Invalid numeric amount"
        amount.isNotEmpty() && paymentAmount <= 0 -> "Amount must be greater than 0"
        paymentAmount > invoice.balance -> "Amount cannot exceed balance (₱${String.format(Locale.getDefault(), "%.2f", invoice.balance)})"
        else -> null
    }

    // Update showReceipt when operationState becomes Success
    LaunchedEffect(operationState) {
        if (operationState is com.example.avenidodentalclinic.util.Resource.Success && lastPayment != null) {
            showReceipt = true
        }
    }

    if (showReceipt && lastPayment != null) {
        AlertDialog(
            onDismissRequest = onDismiss,
            icon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp)) },
            title = { Text("Payment Successful", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReceiptItem("Patient", invoice.patientName)
                    ReceiptItem("Treatment", invoice.treatmentName)
                    ReceiptItem("Payment", "₱${String.format(Locale.getDefault(), "%.2f", lastPayment!!.paymentAmount)}")
                    ReceiptItem("Remaining Balance", "₱${String.format(Locale.getDefault(), "%.2f", invoice.balance - lastPayment!!.paymentAmount)}")
                }
            },
            confirmButton = {
                Button(onClick = onDismiss) {
                    Text("Done")
                }
            }
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Record Payment", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Paying for: ${invoice.treatmentName}")
                    
                    Column {
                        Text("Total Amount: ₱${String.format(Locale.getDefault(), "%.2f", invoice.total)}", style = MaterialTheme.typography.bodySmall)
                        Text("Already Paid: ₱${String.format(Locale.getDefault(), "%.2f", invoice.amountPaid)}", style = MaterialTheme.typography.bodySmall)
                        Text("Remaining Balance: ₱${String.format(Locale.getDefault(), "%.2f", invoice.balance)}", 
                            color = MaterialTheme.colorScheme.error, 
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Payment Amount") },
                        placeholder = { Text("Enter payment amount") },
                        isError = errorText != null,
                        supportingText = { errorText?.let { Text(it) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Box {
                        OutlinedTextField(
                            value = method,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Payment Method") },
                            trailingIcon = { Icon(Icons.Default.ArrowDropDown, null) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(modifier = Modifier.matchParentSize().clickable { expanded = true })
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            methods.forEach { m ->
                                DropdownMenuItem(
                                    text = { Text(m) },
                                    onClick = {
                                        method = m
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = reference,
                        onValueChange = { reference = it },
                        label = { Text("Reference Number (Optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (operationState is com.example.avenidodentalclinic.util.Resource.Error) {
                        Text(
                            text = operationState.message ?: "An error occurred",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val now = Calendar.getInstance().time
                        val payment = Payment(
                            patientId = invoice.patientId,
                            patientName = invoice.patientName,
                            billingId = invoice.id,
                            treatmentId = invoice.treatmentId,
                            treatmentName = invoice.treatmentName,
                            paymentAmount = paymentAmount,
                            paymentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(now),
                            paymentTime = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(now),
                            paymentMethod = method,
                            recordedBy = recordedBy,
                            referenceNumber = reference
                        )
                        lastPayment = payment
                        onConfirm(payment)
                    },
                    enabled = isValidAmount && operationState !is com.example.avenidodentalclinic.util.Resource.Loading
                ) {
                    if (operationState is com.example.avenidodentalclinic.util.Resource.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                    } else {
                        Text("Confirm Payment")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun ReceiptItem(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
    }
}
