package com.example.avenidodentalclinic

import com.example.avenidodentalclinic.domain.model.RolePermissions
import com.example.avenidodentalclinic.domain.model.User
import com.example.avenidodentalclinic.domain.model.UserRole
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RolePermissionsTest {

    private val activeAdmin = User(id = "u1", name = "Admin", role = UserRole.ADMIN, isActive = true)
    private val inactiveAdmin = User(id = "u2", name = "Disabled Admin", role = UserRole.ADMIN, isActive = false)
    private val activeDentist = User(id = "u3", name = "Dr. Santos", role = UserRole.DENTIST, isActive = true)
    private val activeStaff = User(id = "u4", name = "Nurse Ana", role = UserRole.STAFF, isActive = true)
    private val activeReceptionist = User(id = "u5", name = "Front Desk", role = UserRole.RECEPTIONIST, isActive = true)
    private val inactiveStaff = User(id = "u6", name = "Former Staff", role = UserRole.STAFF, isActive = false)

    @Test
    fun publicSelfRegistration_blocksAdminAndAllowsNonAdminRoles() {
        assertFalse(RolePermissions.canSelfRegisterAs(UserRole.ADMIN))
        assertFalse(UserRole.ADMIN in RolePermissions.selfRegistrableRoles)
        assertFalse(UserRole.ADMIN in RolePermissions.assignableStaffRoles)

        assertTrue(RolePermissions.canSelfRegisterAs(UserRole.RECEPTIONIST))
        assertTrue(RolePermissions.canSelfRegisterAs(UserRole.STAFF))
        assertTrue(RolePermissions.canSelfRegisterAs(UserRole.DENTIST))
    }

    @Test
    fun adminRole_hasFullAuthorizedAccessWhenActive() {
        assertTrue(RolePermissions.canManageStaff(activeAdmin))
        assertTrue(RolePermissions.canEditClinicProfile(activeAdmin))
        assertTrue(RolePermissions.canDeletePatient(activeAdmin))
        assertTrue(RolePermissions.canManageTreatmentCatalog(activeAdmin))
        assertTrue(RolePermissions.canDeleteTreatmentCatalog(activeAdmin))
        assertTrue(RolePermissions.canEditDentalChart(activeAdmin))
        assertTrue(RolePermissions.canManageTreatmentRecords(activeAdmin))
        assertTrue(RolePermissions.canDeleteTreatmentRecord(activeAdmin))
        assertTrue(RolePermissions.canManageBilling(activeAdmin))
        assertTrue(RolePermissions.canViewReports(activeAdmin))
    }

    @Test
    fun dentistRole_canPerformClinicalAndCatalogUpdatesButNotAdminActions() {
        assertFalse(RolePermissions.canManageStaff(activeDentist))
        assertFalse(RolePermissions.canEditClinicProfile(activeDentist))
        assertFalse(RolePermissions.canDeletePatient(activeDentist))
        assertFalse(RolePermissions.canDeleteTreatmentCatalog(activeDentist))

        assertTrue(RolePermissions.canManageTreatmentCatalog(activeDentist))
        assertTrue(RolePermissions.canEditDentalChart(activeDentist))
        assertTrue(RolePermissions.canManageTreatmentRecords(activeDentist))
        assertTrue(RolePermissions.canDeleteTreatmentRecord(activeDentist))
        assertTrue(RolePermissions.canManageBilling(activeDentist))
        assertTrue(RolePermissions.canViewReports(activeDentist))
    }

    @Test
    fun staffRole_canAssistClinicalWorkAndBillingButNotAdminOrCatalogDeletes() {
        assertFalse(RolePermissions.canManageStaff(activeStaff))
        assertFalse(RolePermissions.canEditClinicProfile(activeStaff))
        assertFalse(RolePermissions.canDeletePatient(activeStaff))
        assertFalse(RolePermissions.canManageTreatmentCatalog(activeStaff))
        assertFalse(RolePermissions.canDeleteTreatmentCatalog(activeStaff))
        assertFalse(RolePermissions.canDeleteTreatmentRecord(activeStaff))

        assertTrue(RolePermissions.canEditDentalChart(activeStaff))
        assertTrue(RolePermissions.canManageTreatmentRecords(activeStaff))
        assertTrue(RolePermissions.canManageBilling(activeStaff))
        assertTrue(RolePermissions.canViewReports(activeStaff))
    }

    @Test
    fun receptionistRole_isLimitedToFrontDeskAndReadOnlyClinicalData() {
        assertFalse(RolePermissions.canManageStaff(activeReceptionist))
        assertFalse(RolePermissions.canEditClinicProfile(activeReceptionist))
        assertFalse(RolePermissions.canDeletePatient(activeReceptionist))
        assertFalse(RolePermissions.canManageTreatmentCatalog(activeReceptionist))
        assertFalse(RolePermissions.canEditDentalChart(activeReceptionist))
        assertFalse(RolePermissions.canManageTreatmentRecords(activeReceptionist))
        assertFalse(RolePermissions.canDeleteTreatmentRecord(activeReceptionist))

        assertTrue(RolePermissions.canManageBilling(activeReceptionist))
        assertTrue(RolePermissions.canViewReports(activeReceptionist))
    }

    @Test
    fun deactivatedOrNullUsers_haveZeroPermissions() {
        listOf(null, inactiveAdmin, inactiveStaff).forEach { user ->
            assertFalse(RolePermissions.canManageStaff(user))
            assertFalse(RolePermissions.canEditClinicProfile(user))
            assertFalse(RolePermissions.canDeletePatient(user))
            assertFalse(RolePermissions.canManageTreatmentCatalog(user))
            assertFalse(RolePermissions.canEditDentalChart(user))
            assertFalse(RolePermissions.canManageTreatmentRecords(user))
            assertFalse(RolePermissions.canManageBilling(user))
            assertFalse(RolePermissions.canViewReports(user))
        }
    }
}
