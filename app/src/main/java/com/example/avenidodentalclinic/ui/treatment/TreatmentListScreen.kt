package com.example.avenidodentalclinic.ui.treatment

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.avenidodentalclinic.domain.model.Treatment
import com.example.avenidodentalclinic.util.Resource
import java.util.Locale

val SkyBlue = Color(0xFF2196F3)
val LightSkyBlue = Color(0xFFE3F2FD)
val TextBlack = Color(0xFF000000)
val TextGray = Color(0xFF757575)
val BackgroundWhite = Color(0xFFFFFFFF)
val BackgroundLightGray = Color(0xFFF8F9FE)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TreatmentListScreen(
    onAddTreatment: () -> Unit,
    viewModel: TreatmentViewModel = hiltViewModel()
) {
    val treatments by viewModel.treatments.collectAsState()
    val operationState by viewModel.operationState.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var treatmentToEdit by remember { mutableStateOf<Treatment?>(null) }
    var treatmentToDelete by remember { mutableStateOf<Treatment?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val totalValue = treatments.sumOf { it.standardPrice }
    val totalTreatments = treatments.size
    val activeTreatments = treatments.size // Mocking active treatments as total for consistency

    LaunchedEffect(operationState) {
        if (operationState is Resource.Success) {
            snackbarHostState.showSnackbar(operationState.message ?: "Operation successful")
        } else if (operationState is Resource.Error) {
            snackbarHostState.showSnackbar(operationState.message ?: "Error occurred")
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = BackgroundLightGray,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddTreatment,
                containerColor = SkyBlue,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier.padding(bottom = 16.dp, end = 8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Treatment")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Treatments",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black,
                        color = TextBlack
                    )
                    Text(
                        text = "Manage all dental treatments",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextGray
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(LightSkyBlue, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MedicalServices,
                        contentDescription = null,
                        tint = SkyBlue,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .shadow(elevation = 2.dp, shape = RoundedCornerShape(24.dp))
                    .background(BackgroundWhite, RoundedCornerShape(24.dp)),
                placeholder = { Text("Search treatments...", color = TextGray) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextBlack) },
                trailingIcon = { 
                    IconButton(onClick = { /* Filter logic */ }) {
                        Icon(Icons.Default.FilterList, contentDescription = "Filter", tint = SkyBlue)
                    }
                },
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SkyBlue.copy(alpha = 0.5f),
                    unfocusedBorderColor = Color.Transparent,
                    cursorColor = SkyBlue
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Summary Section
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.MedicalServices,
                    label = "Total Treatments",
                    value = "$totalTreatments"
                )
                SummaryCard(
                    modifier = Modifier.weight(1.2f),
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    label = "Total Value",
                    value = "₱${String.format(Locale.getDefault(), "%,.1f", totalValue)}"
                )
                SummaryCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    label = "Active Treatments",
                    value = "$activeTreatments"
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "All Treatments",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextBlack
                )
                Text(
                    text = "Sort by: A-Z",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextBlack,
                    fontWeight = FontWeight.Medium
                )
            }

            val filteredTreatments = treatments.filter {
                it.name.contains(searchQuery, ignoreCase = true)
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp, start = 24.dp, end = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(filteredTreatments, key = { it.id }) { treatment ->
                    TreatmentItem(
                        treatment = treatment,
                        onClick = { treatmentToEdit = treatment },
                        onDelete = { treatmentToDelete = treatment }
                    )
                }
            }
        }
    }

    treatmentToEdit?.let { treatment ->
        EditTreatmentDialog(
            treatment = treatment,
            onDismiss = { treatmentToEdit = null },
            onConfirm = { updatedTreatment ->
                viewModel.updateTreatment(updatedTreatment)
                treatmentToEdit = null
            }
        )
    }

    treatmentToDelete?.let { treatment ->
        DeleteConfirmationDialog(
            treatment = treatment,
            onDismiss = { treatmentToDelete = null },
            onConfirm = {
                viewModel.deleteTreatment(treatment.id)
                treatmentToDelete = null
            }
        )
    }
}

@Composable
fun SummaryCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String
) {
    Card(
        modifier = modifier.height(110.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(LightSkyBlue, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = SkyBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextBlack,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextGray,
                    fontSize = 10.sp,
                    lineHeight = 12.sp
                )
            }
        }
    }
}

@Composable
fun TreatmentItem(treatment: Treatment, onClick: () -> Unit, onDelete: () -> Unit) {
    val category = when {
        treatment.name.contains("Braces", ignoreCase = true) -> "Orthodontics"
        treatment.name.contains("Cleaning", ignoreCase = true) || treatment.name.contains("Prophylaxis", ignoreCase = true) -> "Preventive"
        treatment.name.contains("Filling", ignoreCase = true) || treatment.name.contains("Extraction", ignoreCase = true) -> "Restorative"
        treatment.name.contains("Whitening", ignoreCase = true) || treatment.name.contains("Veneer", ignoreCase = true) -> "Cosmetic"
        treatment.name.contains("X-Ray", ignoreCase = true) || treatment.name.contains("Consultation", ignoreCase = true) -> "Diagnostic"
        else -> "General"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundWhite)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(LightSkyBlue, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MedicalServices,
                    contentDescription = null,
                    tint = SkyBlue,
                    modifier = Modifier.size(28.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = treatment.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextBlack
                )
                if (treatment.description.isNotEmpty()) {
                    Text(
                        text = treatment.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextGray,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    color = LightSkyBlue,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = category,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = SkyBlue,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "₱${String.format(Locale.getDefault(), "%,.1f", treatment.standardPrice)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = SkyBlue,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = TextBlack,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = null,
                    tint = TextGray.copy(alpha = 0.3f),
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
fun EditTreatmentDialog(
    treatment: Treatment,
    onDismiss: () -> Unit,
    onConfirm: (Treatment) -> Unit
) {
    var name by remember { mutableStateOf(treatment.name) }
    var description by remember { mutableStateOf(treatment.description) }
    var price by remember { mutableStateOf(treatment.standardPrice.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Treatment") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it },
                    label = { Text("Price") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val updatedPrice = price.toDoubleOrNull() ?: treatment.standardPrice
                    onConfirm(treatment.copy(name = name, description = description, standardPrice = updatedPrice))
                },
                colors = ButtonDefaults.textButtonColors(contentColor = SkyBlue)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun DeleteConfirmationDialog(
    treatment: Treatment,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete Treatment?") },
        text = { Text("Are you sure you want to delete ${treatment.name}?") },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = Color.Black)
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
