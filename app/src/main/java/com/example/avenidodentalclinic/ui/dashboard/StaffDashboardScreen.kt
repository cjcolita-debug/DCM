package com.example.avenidodentalclinic.ui.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.avenidodentalclinic.domain.model.User

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffDashboardScreen(
    currentUser: User?,
    unreadNotificationsCount: Int = 0,
    onAddPatient: () -> Unit,
    onOpenBilling: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenPatients: () -> Unit,
    onPatientClick: (String) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val colorScheme = MaterialTheme.colorScheme
    val roleLabel = currentUser?.role?.name?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "Staff"

    Scaffold(
        containerColor = colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Header
            item {
                DashboardHeader(
                    clinicName = "${state.clinicName} • $roleLabel Portal",
                    userName = currentUser?.name?.ifBlank { roleLabel } ?: roleLabel,
                    unreadCount = unreadNotificationsCount,
                    onNotificationsClick = onOpenNotifications
                )
            }

            // Quick Stats
            item {
                OverviewStatistics(state)
            }

            // Staff Quick Actions
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Staff Quick Actions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onBackground
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        QuickActionCard(
                            title = "New Patient",
                            description = "Register patient",
                            icon = Icons.Default.PersonAdd,
                            onClick = onAddPatient,
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionCard(
                            title = "Billing",
                            description = "Invoices & payments",
                            icon = Icons.Default.Payments,
                            onClick = onOpenBilling,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        QuickActionCard(
                            title = "Patient Records",
                            description = "Charts & treatments",
                            icon = Icons.Default.People,
                            onClick = onOpenPatients,
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionCard(
                            title = "Reports",
                            description = "Daily collections",
                            icon = Icons.Default.Assessment,
                            onClick = onOpenReports,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Recent Patients
            item {
                SectionHeader("Recent Patient Records")
            }

            if (state.recentPatients.isEmpty()) {
                item {
                    EmptyState("No patient records found")
                }
            } else {
                items(state.recentPatients, key = { it.id }) { patient ->
                    RecentPatientCard(
                        patient = patient,
                        onClick = { onPatientClick(patient.id) }
                    )
                }
            }
        }
    }
}
