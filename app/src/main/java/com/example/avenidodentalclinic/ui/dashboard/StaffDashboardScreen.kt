package com.example.avenidodentalclinic.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.avenidodentalclinic.domain.model.Patient
import com.example.avenidodentalclinic.domain.model.User
import java.text.SimpleDateFormat
import java.util.*

private val SkyBlue = Color(0xFF2196F3)
private val LightSkyBlue = Color(0xFFE3F2FD)
private val TextBlack = Color(0xFF000000)
private val TextGray = Color(0xFF757575)
private val BackgroundWhite = Color(0xFFFFFFFF)
private val BackgroundLightGray = Color(0xFFF8F9FE)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffDashboardScreen(
    currentUser: User?,
    onAddPatient: () -> Unit,
    onAddTreatment: () -> Unit,
    onPatientClick: (String) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val todayDate = remember { SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date()) }

    Scaffold(
        containerColor = BackgroundLightGray
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = todayDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = SkyBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Hello, ${currentUser?.name?.ifBlank { "Staff" } ?: "Staff"} 👋",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = TextBlack
                        )
                        Text(
                            text = "${state.clinicName} (Staff Portal)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = TextGray
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .shadow(elevation = 2.dp, shape = RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp))
                            .background(BackgroundWhite),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Notifications, contentDescription = null, tint = TextBlack)
                    }
                }
            }

            // Quick Stats for Staff
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = BackgroundWhite),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(LightSkyBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.People, contentDescription = null, tint = SkyBlue, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("${state.totalPatients}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = TextBlack)
                            Text("Total Patients", style = MaterialTheme.typography.labelMedium, color = TextGray)
                        }
                    }

                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = BackgroundWhite),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(LightSkyBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.MedicalServices, contentDescription = null, tint = SkyBlue, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("${state.activeTreatmentsCount}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = TextBlack)
                            Text("Active Treatments", style = MaterialTheme.typography.labelMedium, color = TextGray)
                        }
                    }
                }
            }

            // Staff Quick Actions
            item {
                Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
                    Text(
                        "Staff Quick Actions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp))
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(onClick = onAddPatient),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = BackgroundWhite)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(LightSkyBlue),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.PersonAdd, contentDescription = null, tint = SkyBlue, modifier = Modifier.size(24.dp))
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text("New Patient", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextBlack)
                                Text("Register patient", style = MaterialTheme.typography.labelSmall, color = TextGray)
                            }
                        }

                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .shadow(elevation = 2.dp, shape = RoundedCornerShape(20.dp))
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(onClick = onAddTreatment),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = BackgroundWhite)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(LightSkyBlue),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.AddBox, contentDescription = null, tint = SkyBlue, modifier = Modifier.size(24.dp))
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text("Add Record", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextBlack)
                                Text("Record treatment", style = MaterialTheme.typography.labelSmall, color = TextGray)
                            }
                        }
                    }
                }
            }

            // Recent Patient Activities
            item {
                Text(
                    text = "Recent Patient Records",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 12.dp)
                )
            }

            if (state.recentPatients.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("No patient records found", color = TextGray, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                items(state.recentPatients) { patient ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 6.dp)
                            .clickable { onPatientClick(patient.id) },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = BackgroundWhite),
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
                                Icon(Icons.Default.Person, contentDescription = null, tint = SkyBlue)
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(patient.fullName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = TextBlack)
                                Text("Age: ${patient.age ?: "N/A"} | ${patient.gender}", style = MaterialTheme.typography.labelMedium, color = TextGray)
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextGray.copy(alpha = 0.3f))
                        }
                    }
                }
            }
        }
    }
}
