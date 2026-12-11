package com.example.avenidodentalclinic.ui

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Register : Screen("register")
    object Dashboard : Screen("dashboard")
    object PatientList : Screen("patients")
    object PatientProfile : Screen("patient_profile/{patientId}") {
        fun createRoute(patientId: String) = "patient_profile/$patientId"
    }
    object EditPatient : Screen("edit_patient/{patientId}") {
        fun createRoute(patientId: String) = "edit_patient/$patientId"
    }
    object Billing : Screen("billing")
    object Notifications : Screen("notifications")
    object AddInvoice : Screen("add_invoice?patientId={patientId}") {
        fun createRoute(patientId: String? = null) = if (patientId != null) "add_invoice?patientId=$patientId" else "add_invoice"
    }
    object Reports : Screen("reports")
    object Settings : Screen("settings")
    object StaffManagement : Screen("staff_management")
    object AddTreatmentRecord : Screen("add_treatment_record/{patientId}") {
        fun createRoute(patientId: String) = "add_treatment_record/$patientId"
    }
    object ComingSoon : Screen("coming_soon/{featureName}") {
        fun createRoute(featureName: String) = "coming_soon/$featureName"
    }
}
