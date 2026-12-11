package com.example.avenidodentalclinic.domain.model

object RolePermissions {
    val selfRegistrableRoles: List<UserRole> = listOf(
        UserRole.RECEPTIONIST,
        UserRole.STAFF,
        UserRole.DENTIST
    )

    val assignableStaffRoles: List<UserRole> = listOf(
        UserRole.STAFF,
        UserRole.DENTIST,
        UserRole.RECEPTIONIST
    )

    fun canSelfRegisterAs(role: UserRole): Boolean = role != UserRole.ADMIN

    fun canManageStaff(user: User?): Boolean =
        user != null && user.isActive && user.role == UserRole.ADMIN

    fun canEditClinicProfile(user: User?): Boolean =
        user != null && user.isActive && user.role == UserRole.ADMIN

    fun canDeletePatient(user: User?): Boolean =
        user != null && user.isActive && user.role == UserRole.ADMIN

    fun canManageTreatmentCatalog(user: User?): Boolean =
        user != null && user.isActive && (user.role == UserRole.ADMIN || user.role == UserRole.DENTIST)

    fun canDeleteTreatmentCatalog(user: User?): Boolean =
        user != null && user.isActive && user.role == UserRole.ADMIN

    fun canEditDentalChart(user: User?): Boolean =
        user != null && user.isActive && user.role in listOf(UserRole.ADMIN, UserRole.DENTIST, UserRole.STAFF)

    fun canManageTreatmentRecords(user: User?): Boolean =
        user != null && user.isActive && user.role in listOf(UserRole.ADMIN, UserRole.DENTIST, UserRole.STAFF)

    fun canDeleteTreatmentRecord(user: User?): Boolean =
        user != null && user.isActive && (user.role == UserRole.ADMIN || user.role == UserRole.DENTIST)

    fun canManageBilling(user: User?): Boolean =
        user != null && user.isActive

    fun canViewReports(user: User?): Boolean =
        user != null && user.isActive
}
