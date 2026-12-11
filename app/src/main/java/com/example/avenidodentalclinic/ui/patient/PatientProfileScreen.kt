package com.example.avenidodentalclinic.ui.patient

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.avenidodentalclinic.domain.model.*
import com.example.avenidodentalclinic.ui.billing.RecordPaymentDialog
import com.example.avenidodentalclinic.ui.theme.PastelBlue
import com.example.avenidodentalclinic.ui.theme.PastelOrange
import com.example.avenidodentalclinic.ui.theme.Primary
import com.example.avenidodentalclinic.util.Resource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientProfileScreen(
    onBack: () -> Unit,
    onEditPatient: (String) -> Unit,
    onAddTreatment: (String) -> Unit,
    onAddCharge: (String) -> Unit,
    currentUser: User?,
    viewModel: PatientProfileViewModel = hiltViewModel()
) {
    val patient by viewModel.patient.collectAsState()
    val invoices by viewModel.invoices.collectAsState()
    val payments by viewModel.payments.collectAsState()
    val treatmentRecords by viewModel.treatmentRecords.collectAsState()
    val files by viewModel.files.collectAsState()
    val operationState by viewModel.operationState.collectAsState()

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showDeleteFileDialog by remember { mutableStateOf<PatientFile?>(null) }
    var showPaymentDialog by remember { mutableStateOf<Invoice?>(null) }
    var previewFile by remember { mutableStateOf<PatientFile?>(null) }
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Info", "Treatments", "Billing", "Files")
    
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val onCallPatient = { phoneNumber: String ->
        if (phoneNumber.isNotBlank()) {
            val intent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.parse("tel:${Uri.encode(phoneNumber)}")
            }
            try {
                context.startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(context, "No app found to handle call", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "No phone number available for this patient.", Toast.LENGTH_SHORT).show()
        }
    }

    val onTextPatient = { phoneNumber: String ->
        if (phoneNumber.isNotBlank()) {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:${Uri.encode(phoneNumber)}")
            }
            try {
                context.startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(context, "No app found to handle SMS", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "No phone number available for this patient.", Toast.LENGTH_SHORT).show()
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            scope.launch {
                try {
                    val inputStream = context.contentResolver.openInputStream(it)
                    val bytes = inputStream?.readBytes()
                    if (bytes != null) {
                        val fileName = "image_${System.currentTimeMillis()}.jpg"
                        viewModel.uploadFile(fileName, bytes)
                    }
                    inputStream?.close()
                } catch (e: Exception) {
                    Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Patient Profile", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { onCallPatient(patient?.contactNumber ?: "") }) {
                        Icon(Icons.Default.Phone, contentDescription = "Call")
                    }
                    IconButton(onClick = { onTextPatient(patient?.contactNumber ?: "") }) {
                        Icon(Icons.AutoMirrored.Filled.Message, contentDescription = "Text")
                    }
                    IconButton(onClick = { onEditPatient(patient?.id ?: "") }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit")
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        if (patient == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Patient not found", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            Column(modifier = Modifier.padding(innerPadding)) {
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = Primary,
                    edgePadding = 16.dp,
                    divider = {}
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title) }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
                ) {
                    when (selectedTab) {
                        0 -> { // Info
                            item { PatientInfoSection(patient!!) }
                        }
                        1 -> { // Treatments
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SectionHeader("Treatments")
                                    Button(
                                        onClick = { onAddTreatment(patient!!.id) },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Add Treatment", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            if (treatmentRecords.isEmpty()) {
                                item { EmptyState("No treatments recorded") }
                            } else {
                                items(treatmentRecords) { record ->
                                    TreatmentRecordItem(
                                        record = record,
                                        onEdit = { /* TODO */ },
                                        onDelete = { viewModel.deleteTreatmentRecord(record.id) }
                                    )
                                }
                            }
                        }
                        2 -> { // Billing
                            item { 
                                BillingSummarySection(
                                    patient = patient!!, 
                                    invoices = invoices, 
                                    onAddCharge = { onAddCharge(patient!!.id) },
                                    onReceivePayment = { 
                                        val unpaidInvoice = invoices.find { it.balance > 0 }
                                        if (unpaidInvoice != null) {
                                            showPaymentDialog = unpaidInvoice
                                        }
                                    }
                                ) 
                            }
                            
                            item { SectionHeader("Charges") }
                            if (invoices.isEmpty()) {
                                item { EmptyState("No charges recorded") }
                            } else {
                                items(invoices) { invoice ->
                                    InvoiceItem(invoice)
                                }
                            }

                            item { SectionHeader("Payment History") }
                            if (payments.isEmpty()) {
                                item { EmptyState("No payment history") }
                            } else {
                                items(payments) { payment ->
                                    PaymentHistoryItem(payment)
                                }
                            }
                        }
                        3 -> { // Files
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SectionHeader("Files")
                                    Button(
                                        onClick = { imagePicker.launch("image/*") },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        enabled = operationState !is Resource.Loading
                                    ) {
                                        if (operationState is Resource.Loading) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                                        } else {
                                            Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Upload", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            if (files.isEmpty()) {
                                item { EmptyState("No files uploaded") }
                            } else {
                                // Group images in rows of 2 for a grid-like feel in LazyColumn
                                val chunks = files.chunked(2)
                                items(chunks) { rowFiles ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        rowFiles.forEach { file ->
                                            FileCard(
                                                file = file,
                                                onDelete = { showDeleteFileDialog = file },
                                                onClick = { previewFile = file },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (rowFiles.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Patient") },
            text = { Text("Are you sure you want to delete this patient record? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deletePatient()
                        showDeleteDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDeleteFileDialog != null) {
        AlertDialog(
            onDismissRequest = { showDeleteFileDialog = null },
            title = { Text("Delete File") },
            text = { Text("Are you sure you want to delete '${showDeleteFileDialog!!.fileName}'? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteFile(showDeleteFileDialog!!.id, showDeleteFileDialog!!.fileUrl)
                        showDeleteFileDialog = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteFileDialog = null }) {
                    Text("Cancel")
                }
            }
        )
    }
    
    if (previewFile != null) {
        FilePreviewDialog(
            file = previewFile!!,
            onDismiss = { previewFile = null }
        )
    }

    if (showPaymentDialog != null) {
        RecordPaymentDialog(
            invoice = showPaymentDialog!!,
            recordedBy = currentUser?.name ?: "Unknown",
            operationState = operationState,
            onDismiss = { 
                showPaymentDialog = null
                viewModel.resetOperationState()
            },
            onConfirm = { payment ->
                viewModel.recordPayment(payment)
            }
        )
    }

    LaunchedEffect(operationState) {
        if (operationState is Resource.Success) {
            if (patient == null) {
                onBack()
            } else {
                Toast.makeText(context, "Operation successful", Toast.LENGTH_SHORT).show()
                viewModel.resetOperationState()
            }
        } else if (operationState is Resource.Error) {
            Toast.makeText(context, (operationState as Resource.Error).message ?: "Error occurred", Toast.LENGTH_SHORT).show()
            viewModel.resetOperationState()
        }
    }
}

@Composable
fun PatientInfoSection(patient: Patient) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = patient.fullName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            
            InfoItem(Icons.Default.Person, "Age", "${patient.age ?: "N/A"}")
            InfoItem(Icons.Default.Wc, "Gender", patient.gender)
            InfoItem(Icons.Default.Phone, "Phone", patient.contactNumber)
            if (patient.email.isNotBlank()) {
                InfoItem(Icons.Default.Email, "Email", patient.email)
            }
            InfoItem(Icons.Default.LocationOn, "Address", patient.address)
            
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            
            Text("Medical History", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(patient.medicalHistory.ifBlank { "None reported" }, style = MaterialTheme.typography.bodyMedium, color = Color.DarkGray)
            
            Text("Allergies", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(patient.allergies.ifBlank { "None reported" }, style = MaterialTheme.typography.bodyMedium, color = Color.DarkGray)
        }
    }
}

@Composable
fun InfoItem(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = Primary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun BillingSummarySection(
    patient: Patient,
    invoices: List<Invoice>,
    onAddCharge: () -> Unit,
    onReceivePayment: () -> Unit
) {
    val totalCharges = invoices.sumOf { it.total }
    val totalPaid = invoices.sumOf { it.amountPaid }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Primary),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Billing Overview", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium)
                TextButton(onClick = onAddCharge, colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Charge", style = MaterialTheme.typography.labelSmall)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Column {
                    Text("Remaining Balance", color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodySmall)
                    Text("₱${String.format(Locale.getDefault(), "%.2f", patient.outstandingBalance)}", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onReceivePayment,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Primary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Receive Payment", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Total Charges", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                    Text("₱${String.format(Locale.getDefault(), "%.2f", totalCharges)}", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Total Paid", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                    Text("₱${String.format(Locale.getDefault(), "%.2f", totalPaid)}", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun PaymentHistoryItem(payment: Payment) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(40.dp).background(PastelBlue.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = Primary)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("₱${String.format(Locale.getDefault(), "%.2f", payment.paymentAmount)}", fontWeight = FontWeight.Bold)
                Text("${payment.paymentMethod} | ${payment.treatmentName}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                if (payment.referenceNumber.isNotBlank()) {
                    Text("Ref: ${payment.referenceNumber}", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(payment.paymentDate, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                Text(payment.paymentTime, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
            }
        }
    }
}

@Composable
fun FileCard(
    file: PatientFile,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(PastelBlue.copy(alpha = 0.2f))
            ) {
                if (file.fileUrl.isNotBlank()) {
                    AsyncImage(
                        model = file.fileUrl,
                        contentDescription = file.fileName,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        Icons.Default.Image,
                        contentDescription = null,
                        modifier = Modifier.align(Alignment.Center).size(48.dp),
                        tint = Primary.copy(alpha = 0.5f)
                    )
                }
                
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(32.dp)
                        .background(Color.White.copy(alpha = 0.7f), CircleShape)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                }
            }
            
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = file.fileName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = file.uploadDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Gray
                )
            }
        }
    }
}

@Composable
fun FilePreviewDialog(
    file: PatientFile,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.9f))
                .clickable { onDismiss() }
        ) {
            AsyncImage(
                model = file.fileUrl,
                contentDescription = file.fileName,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
                    .padding(16.dp),
                contentScale = ContentScale.Fit
            )
            
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(file.fileName, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(file.uploadDate, color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
            }
            
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
            }
        }
    }
}

@Composable
fun EmptyState(message: String) {
    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(message, color = Color.Gray, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun TreatmentRecordItem(record: TreatmentRecord, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(record.treatmentName, fontWeight = FontWeight.Bold, color = Primary, style = MaterialTheme.typography.titleMedium)
                Text(record.date, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    DetailText("Original Price", "₱${String.format(Locale.getDefault(), "%.2f", record.originalPrice)}")
                    DetailText("Discount", "₱${String.format(Locale.getDefault(), "%.2f", record.discount)}")
                }
                Column(modifier = Modifier.weight(1f)) {
                    DetailText("Amount Paid", "₱${String.format(Locale.getDefault(), "%.2f", record.amountPaid)}")
                    DetailText("Balance", "₱${String.format(Locale.getDefault(), "%.2f", record.balance)}", color = if (record.balance > 0) MaterialTheme.colorScheme.error else Color.Gray)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = record.status,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = when(record.status) {
                        "Paid" -> MaterialTheme.colorScheme.primary
                        "Partially Paid" -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.error
                    }
                )
                
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(20.dp), tint = Primary)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            if (record.diagnosis.isNotBlank() || record.notes.isNotBlank()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                if (record.diagnosis.isNotBlank()) {
                    Text("Diagnosis: ${record.diagnosis}", style = MaterialTheme.typography.bodySmall)
                }
                if (record.notes.isNotBlank()) {
                    Text("Notes: ${record.notes}", style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
                }
            }
        }
    }
}

@Composable
fun InvoiceItem(invoice: Invoice) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(40.dp).background(PastelOrange.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Receipt, contentDescription = null, tint = Color(0xFFE65100))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(invoice.treatmentName, fontWeight = FontWeight.Bold)
                Text("Total: ₱${String.format(Locale.getDefault(), "%.2f", invoice.total)} | Bal: ₱${String.format(Locale.getDefault(), "%.2f", invoice.balance)}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            Text(
                text = when(invoice.status) {
                    "PAID" -> "Paid"
                    "PARTIALLY_PAID" -> "Partial"
                    else -> "Unpaid"
                },
                style = MaterialTheme.typography.labelSmall,
                color = when(invoice.status) {
                    "PAID" -> MaterialTheme.colorScheme.primary
                    "PARTIALLY_PAID" -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.error
                },
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun DetailText(label: String, value: String, color: Color = Color.Unspecified) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = color)
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 8.dp)
    )
}
