package com.example.avenidodentalclinic.ui.staff

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.avenidodentalclinic.domain.model.ActivityLog
import com.example.avenidodentalclinic.domain.model.User
import com.example.avenidodentalclinic.util.Resource
import java.text.SimpleDateFormat
import java.util.*

private val SkyBlue = Color(0xFF2196F3)
private val LightSkyBlue = Color(0xFFE3F2FD)
private val TextBlack = Color(0xFF1A1C1E)
private val TextGray = Color(0xFF757575)
private val BackgroundLightGray = Color(0xFFF8F9FE)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffManagementScreen(
    onBack: () -> Unit,
    viewModel: StaffViewModel = hiltViewModel()
) {
    val staffAccounts by viewModel.staffAccounts.collectAsState()
    val activityLogs by viewModel.activityLogs.collectAsState()
    val operationState by viewModel.operationState.collectAsState()
    
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingStaff by remember { mutableStateOf<User?>(null) }
    
    val context = LocalContext.current

    LaunchedEffect(operationState) {
        if (operationState is Resource.Success) {
            Toast.makeText(context, (operationState as Resource.Success).message ?: "Success", Toast.LENGTH_SHORT).show()
            showAddDialog = false
            editingStaff = null
            viewModel.resetOperationState()
        } else if (operationState is Resource.Error) {
            Toast.makeText(context, (operationState as Resource.Error).message ?: "Error occurred", Toast.LENGTH_SHORT).show()
            viewModel.resetOperationState()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "Staff Management", 
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = TextBlack
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextBlack)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BackgroundLightGray),
                actions = {
                    if (selectedTab == 0) {
                        IconButton(
                            onClick = { showAddDialog = true },
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .size(40.dp)
                                .background(SkyBlue, CircleShape)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add Staff", tint = Color.White)
                        }
                    }
                }
            )
        },
        containerColor = BackgroundLightGray
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            // Tabs: Accounts vs Activity Logs
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.White,
                contentColor = SkyBlue
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Staff Accounts", fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Activity Logs", fontWeight = FontWeight.Bold) }
                )
            }

            if (selectedTab == 0) {
                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                        .height(56.dp)
                        .shadow(elevation = 1.dp, shape = RoundedCornerShape(28.dp)),
                    placeholder = { Text("Search staff by name or email...", color = TextGray) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SkyBlue) },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = SkyBlue,
                        unfocusedBorderColor = Color.Transparent
                    )
                )

                val filteredStaff = staffAccounts.filter { 
                    it.name.contains(searchQuery, ignoreCase = true) || it.email.contains(searchQuery, ignoreCase = true)
                }

                if (filteredStaff.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No staff accounts found.", color = TextGray)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredStaff) { staff ->
                            StaffAccountCard(
                                staff = staff,
                                onEdit = { editingStaff = staff },
                                onToggleStatus = { viewModel.toggleStaffStatus(staff.id, staff.isActive) }
                            )
                        }
                    }
                }
            } else {
                // Activity Logs List
                if (activityLogs.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No activity logs recorded yet.", color = TextGray)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(activityLogs) { log ->
                            ActivityLogCard(log = log)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddStaffDialog(
            isLoading = operationState is Resource.Loading,
            onDismiss = { showAddDialog = false },
            onConfirm = { name, email, password, phone, position ->
                viewModel.createStaffAccount(name, email, password, phone, position)
            }
        )
    }

    if (editingStaff != null) {
        EditStaffDialog(
            staff = editingStaff!!,
            isLoading = operationState is Resource.Loading,
            onDismiss = { editingStaff = null },
            onConfirm = { updatedStaff ->
                viewModel.updateStaffAccount(updatedStaff)
            }
        )
    }
}

@Composable
fun StaffAccountCard(
    staff: User,
    onEdit: () -> Unit,
    onToggleStatus: () -> Unit
) {
    val createdDate = remember(staff.createdAt) {
        if (staff.createdAt > 0) {
            SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(staff.createdAt))
        } else "N/A"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(LightSkyBlue),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Badge, contentDescription = null, tint = SkyBlue)
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(staff.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextBlack)
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .background(
                                if (staff.isActive) SkyBlue.copy(alpha = 0.15f) else Color.Gray.copy(alpha = 0.15f),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            if (staff.isActive) "Active" else "Inactive",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (staff.isActive) SkyBlue else Color.Gray
                        )
                    }
                }
                Text("${staff.position.ifBlank { "Staff" }} • ${staff.email}", style = MaterialTheme.typography.bodySmall, color = TextGray)
                if (staff.phoneNumber.isNotBlank()) {
                    Text("Phone: ${staff.phoneNumber}", style = MaterialTheme.typography.labelSmall, color = TextGray)
                }
                Text("Created: $createdDate", style = MaterialTheme.typography.labelSmall, color = TextGray.copy(alpha = 0.7f))
            }

            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Edit Staff", tint = SkyBlue)
            }
            IconButton(onClick = onToggleStatus) {
                Icon(
                    imageVector = if (staff.isActive) Icons.Default.Block else Icons.Default.CheckCircle,
                    contentDescription = if (staff.isActive) "Deactivate" else "Activate",
                    tint = if (staff.isActive) MaterialTheme.colorScheme.error else SkyBlue
                )
            }
        }
    }
}

@Composable
fun ActivityLogCard(log: ActivityLog) {
    val dateStr = remember(log.timestamp) {
        SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(log.timestamp))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(LightSkyBlue),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.History, contentDescription = null, tint = SkyBlue)
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(log.action, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = TextBlack)
                Text("${log.userName} (${log.userRole})", style = MaterialTheme.typography.labelMedium, color = SkyBlue)
                if (log.details.isNotBlank()) {
                    Text(log.details, style = MaterialTheme.typography.bodySmall, color = TextGray)
                }
                Text(dateStr, style = MaterialTheme.typography.labelSmall, color = TextGray.copy(alpha = 0.6f))
            }
        }
    }
}

@Composable
fun AddStaffDialog(
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var position by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = { Text("Add New Staff Account", fontWeight = FontWeight.Bold, color = TextBlack) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Temporary Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it },
                    label = { Text("Phone Number") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                OutlinedTextField(
                    value = position,
                    onValueChange = { position = it },
                    label = { Text("Position (e.g., Receptionist, Hygienist)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && email.isNotBlank() && password.isNotBlank()) {
                        onConfirm(name, email, password, phoneNumber, position)
                    }
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = SkyBlue),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                } else {
                    Text("Create Account", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) {
                Text("Cancel", color = TextGray)
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(24.dp)
    )
}

@Composable
fun EditStaffDialog(
    staff: User,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (User) -> Unit
) {
    var name by remember { mutableStateOf(staff.name) }
    var phoneNumber by remember { mutableStateOf(staff.phoneNumber) }
    var position by remember { mutableStateOf(staff.position) }

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = { Text("Edit Staff Account", fontWeight = FontWeight.Bold, color = TextBlack) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it },
                    label = { Text("Phone Number") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                OutlinedTextField(
                    value = position,
                    onValueChange = { position = it },
                    label = { Text("Position") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onConfirm(staff.copy(name = name, phoneNumber = phoneNumber, position = position))
                    }
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = SkyBlue),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                } else {
                    Text("Save Changes", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isLoading) {
                Text("Cancel", color = TextGray)
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(24.dp)
    )
}
