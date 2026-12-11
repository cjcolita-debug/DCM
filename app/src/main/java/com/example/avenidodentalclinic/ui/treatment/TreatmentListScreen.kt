package com.example.avenidodentalclinic.ui.treatment

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.avenidodentalclinic.domain.model.RolePermissions
import com.example.avenidodentalclinic.domain.model.Treatment
import com.example.avenidodentalclinic.domain.model.User
import com.example.avenidodentalclinic.util.Resource
import com.example.avenidodentalclinic.util.ValidationUtils

private enum class TreatmentSort(val label: String) {
    NAME_ASC("A–Z"),
    PRICE_ASC("Price: Low"),
    PRICE_DESC("Price: High")
}

private fun resolveTreatmentCategory(treatment: Treatment): String = when {
    treatment.name.contains("Braces", ignoreCase = true) || treatment.name.contains("Retainer", ignoreCase = true) -> "Orthodontics"
    treatment.name.contains("Cleaning", ignoreCase = true) ||
        treatment.name.contains("Prophylaxis", ignoreCase = true) ||
        treatment.name.contains("Fluoride", ignoreCase = true) ||
        treatment.name.contains("Sealant", ignoreCase = true) -> "Preventive"
    treatment.name.contains("Filling", ignoreCase = true) ||
        treatment.name.contains("Extraction", ignoreCase = true) ||
        treatment.name.contains("Root Canal", ignoreCase = true) ||
        treatment.name.contains("Crown", ignoreCase = true) ||
        treatment.name.contains("Bridge", ignoreCase = true) ||
        treatment.name.contains("Denture", ignoreCase = true) -> "Restorative"
    treatment.name.contains("Whitening", ignoreCase = true) || treatment.name.contains("Veneer", ignoreCase = true) -> "Cosmetic"
    treatment.name.contains("X-Ray", ignoreCase = true) || treatment.name.contains("Consultation", ignoreCase = true) -> "Diagnostic"
    else -> "General"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TreatmentListScreen(
    onAddTreatment: () -> Unit,
    currentUser: User? = null,
    viewModel: TreatmentViewModel = hiltViewModel()
) {
    val canManageCatalog = RolePermissions.canManageTreatmentCatalog(currentUser)
    val canDeleteCatalog = RolePermissions.canDeleteTreatmentCatalog(currentUser)
    val treatments by viewModel.treatments.collectAsState()
    val activeCasesCount by viewModel.activePatientTreatmentsCount.collectAsState()
    val operationState by viewModel.operationState.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var sortOption by remember { mutableStateOf(TreatmentSort.NAME_ASC) }
    var showSortMenu by remember { mutableStateOf(false) }
    var treatmentToEdit by remember { mutableStateOf<Treatment?>(null) }
    var treatmentToDelete by remember { mutableStateOf<Treatment?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val colorScheme = MaterialTheme.colorScheme

    val categories = listOf("All", "Preventive", "Restorative", "Orthodontics", "Cosmetic", "Diagnostic", "General")
    val avgPrice = remember(treatments) {
        if (treatments.isEmpty()) 0.0 else treatments.sumOf { it.standardPrice } / treatments.size
    }

    val filteredTreatments = remember(treatments, searchQuery, selectedCategory, sortOption) {
        val filtered = treatments.filter { treatment ->
            val matchesSearch = searchQuery.isBlank() ||
                treatment.name.contains(searchQuery, ignoreCase = true) ||
                treatment.description.contains(searchQuery, ignoreCase = true)
            val matchesCategory = selectedCategory == "All" || resolveTreatmentCategory(treatment) == selectedCategory
            matchesSearch && matchesCategory
        }
        when (sortOption) {
            TreatmentSort.NAME_ASC -> filtered.sortedBy { it.name.lowercase() }
            TreatmentSort.PRICE_ASC -> filtered.sortedBy { it.standardPrice }
            TreatmentSort.PRICE_DESC -> filtered.sortedByDescending { it.standardPrice }
        }
    }

    LaunchedEffect(operationState) {
        if (operationState is Resource.Success) {
            snackbarHostState.showSnackbar(operationState.message ?: "Operation successful")
            viewModel.resetOperationState()
        } else if (operationState is Resource.Error) {
            snackbarHostState.showSnackbar(operationState.message ?: "Error occurred")
            viewModel.resetOperationState()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colorScheme.background,
        floatingActionButton = {
            if (canManageCatalog) {
                FloatingActionButton(
                    onClick = onAddTreatment,
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary,
                    shape = CircleShape,
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Treatment")
                }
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
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Treatments",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onBackground
                    )
                    Text(
                        text = "Service catalog & standard pricing",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MedicalServices,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                placeholder = { Text("Search treatments...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colorScheme.primary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colorScheme.surface,
                    unfocusedContainerColor = colorScheme.surface
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Category Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(category) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Summary Section
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.MedicalServices,
                    label = "Services",
                    value = "${treatments.size}"
                )
                SummaryCard(
                    modifier = Modifier.weight(1.25f),
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    label = "Avg. Price",
                    value = ValidationUtils.formatCurrency(avgPrice)
                )
                SummaryCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.PendingActions,
                    label = "Active Cases",
                    value = "$activeCasesCount"
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Catalog (${filteredTreatments.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onBackground
                )
                Box {
                    TextButton(onClick = { showSortMenu = true }) {
                        Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sort: ${sortOption.label}", style = MaterialTheme.typography.labelLarge)
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        TreatmentSort.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    sortOption = option
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
            }

            if (filteredTreatments.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No treatments match your search.",
                        color = colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp, start = 20.dp, end = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredTreatments, key = { it.id }) { treatment ->
                        TreatmentItem(
                            treatment = treatment,
                            canEdit = canManageCatalog,
                            canDelete = canDeleteCatalog,
                            onClick = { if (canManageCatalog) treatmentToEdit = treatment },
                            onDelete = { if (canDeleteCatalog) treatmentToDelete = treatment }
                        )
                    }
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
    val colorScheme = MaterialTheme.colorScheme
    Card(
        modifier = modifier.height(98.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(colorScheme.primaryContainer, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
fun TreatmentItem(
    treatment: Treatment,
    canEdit: Boolean = true,
    canDelete: Boolean = true,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val category = resolveTreatmentCategory(treatment)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = canEdit, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MedicalServices,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = treatment.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface
                )
                if (treatment.description.isNotEmpty()) {
                    Text(
                        text = treatment.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = category,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (treatment.estimatedDuration.isNotBlank()) {
                        Text(
                            text = treatment.estimatedDuration,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = ValidationUtils.formatCurrency(treatment.standardPrice),
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                if (canDelete) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete",
                            tint = colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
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
    var duration by remember { mutableStateOf(treatment.estimatedDuration) }

    val parsedPrice = price.toDoubleOrNull()
    val priceError = price.isNotBlank() && (parsedPrice == null || parsedPrice < 0.0)
    val isValid = name.isNotBlank() && parsedPrice != null && parsedPrice >= 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Treatment", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Treatment Name *") },
                    singleLine = true,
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
                    label = { Text("Standard Price (₱) *") },
                    isError = priceError,
                    supportingText = if (priceError) { { Text("Enter a valid non-negative price") } } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = duration,
                    onValueChange = { duration = it },
                    label = { Text("Estimated Duration") },
                    placeholder = { Text("e.g. 30 mins") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        treatment.copy(
                            name = name.trim(),
                            description = description.trim(),
                            standardPrice = parsedPrice ?: treatment.standardPrice,
                            estimatedDuration = duration.trim()
                        )
                    )
                },
                enabled = isValid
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
        title = { Text("Delete Treatment?", fontWeight = FontWeight.Bold) },
        text = { Text("Are you sure you want to remove '${treatment.name}' from the treatment catalog?") },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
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
