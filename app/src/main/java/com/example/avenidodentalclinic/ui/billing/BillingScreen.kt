package com.example.avenidodentalclinic.ui.billing

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.avenidodentalclinic.domain.model.Invoice
import com.example.avenidodentalclinic.domain.model.PaymentStatus
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillingScreen(
    onAddInvoice: () -> Unit,
    currentUser: com.example.avenidodentalclinic.domain.model.User?,
    viewModel: BillingViewModel = hiltViewModel()
) {
    val invoices by viewModel.invoices.collectAsState()
    val operationState by viewModel.operationState.collectAsState()
    var selectedInvoice by remember { mutableStateOf<Invoice?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Billing & Invoices") })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddInvoice) {
                Icon(Icons.Default.Add, contentDescription = "New Invoice")
            }
        }
    ) { innerPadding ->
        LazyColumn(modifier = Modifier.padding(innerPadding)) {
            items(invoices) { invoice ->
                InvoiceItem(invoice, onRecordPayment = { selectedInvoice = invoice })
            }
        }
    }

    if (selectedInvoice != null) {
        RecordPaymentDialog(
            invoice = selectedInvoice!!,
            recordedBy = currentUser?.name ?: "Unknown",
            operationState = operationState,
            onDismiss = { 
                selectedInvoice = null
                viewModel.resetOperationState()
            },
            onConfirm = { payment ->
                viewModel.recordPayment(payment)
            }
        )
    }
}

@Composable
fun InvoiceItem(invoice: Invoice, onRecordPayment: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(invoice.patientName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text(invoice.treatmentName, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                }
                
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = when(invoice.status) {
                        "PAID" -> MaterialTheme.colorScheme.primaryContainer
                        "PARTIALLY_PAID" -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.errorContainer
                    }
                ) {
                    Text(
                        text = when(invoice.status) {
                            "PAID" -> "Paid"
                            "PARTIALLY_PAID" -> "Partially Paid"
                            else -> "Unpaid"
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when(invoice.status) {
                            "PAID" -> MaterialTheme.colorScheme.primary
                            "PARTIALLY_PAID" -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.error
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(modifier = Modifier.alpha(0.5f))
            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Total Amount", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    Text("₱${String.format(Locale.getDefault(), "%.2f", invoice.total)}", fontWeight = FontWeight.SemiBold)
                }
                Column {
                    Text("Paid", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    Text("₱${String.format(Locale.getDefault(), "%.2f", invoice.amountPaid)}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
                Column {
                    Text("Balance", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    Text("₱${String.format(Locale.getDefault(), "%.2f", invoice.balance)}", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(invoice.date, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                
                if (invoice.status != "PAID") {
                    Button(
                        onClick = onRecordPayment,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 24.dp)
                    ) {
                        Text("Pay")
                    }
                } else {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

