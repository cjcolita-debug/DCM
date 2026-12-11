package com.example.avenidodentalclinic.data.repository

import com.example.avenidodentalclinic.domain.model.ActivityLog
import com.example.avenidodentalclinic.domain.model.RolePermissions
import com.example.avenidodentalclinic.domain.model.User
import com.example.avenidodentalclinic.domain.model.UserRole
import com.example.avenidodentalclinic.domain.repository.StaffRepository
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class StaffRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : StaffRepository {

    private val usersCollection = firestore.collection("users")
    private val logsCollection = firestore.collection("activity_logs")

    private suspend fun requireActiveAdmin(): String {
        val uid = auth.currentUser?.uid
            ?: throw SecurityException("Authentication required.")
        val doc = usersCollection.document(uid).get().await()
        val role = doc.getString("role")
        val isActive = doc.getBoolean("isActive") ?: false
        if (role != UserRole.ADMIN.name || !isActive) {
            throw SecurityException("Only active administrators can perform this action.")
        }
        return uid
    }

    override fun getStaffAccounts(): Flow<List<User>> = callbackFlow {
        val listener = usersCollection
            .whereIn("role", listOf(UserRole.STAFF.name, UserRole.DENTIST.name, UserRole.RECEPTIONIST.name))
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val staffList = snapshot?.documents?.mapNotNull { doc ->
                    runCatching { doc.toObject(User::class.java)?.copy(id = doc.id) }.getOrNull()
                }?.sortedBy { it.name.lowercase() } ?: emptyList()
                trySend(staffList)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun createStaffAccount(
        name: String,
        email: String,
        password: String,
        phoneNumber: String,
        position: String,
        role: UserRole
    ): Result<Unit> = try {
        requireActiveAdmin()
        if (role !in RolePermissions.assignableStaffRoles) {
            throw SecurityException("Invalid staff role assignment.")
        }

        // Create user using a secondary FirebaseApp instance to avoid logging out current Admin
        val context = FirebaseApp.getInstance().applicationContext
        val secondaryApp = try {
            FirebaseApp.getInstance("SecondaryApp")
        } catch (e: Exception) {
            FirebaseApp.initializeApp(context, FirebaseApp.getInstance().options, "SecondaryApp")
        }
        val secondaryAuth = FirebaseAuth.getInstance(secondaryApp)

        val cleanEmail = email.trim()
        val createResult = secondaryAuth.createUserWithEmailAndPassword(cleanEmail, password).await()
        val uid = createResult.user?.uid ?: throw Exception("Failed to generate user ID")
        secondaryAuth.signOut()

        val newUser = User(
            id = uid,
            name = name.trim(),
            email = cleanEmail,
            phoneNumber = phoneNumber.trim(),
            position = position.trim(),
            role = role,
            isActive = true,
            createdAt = System.currentTimeMillis()
        )

        usersCollection.document(uid).set(newUser).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updateStaffAccount(staff: User): Result<Unit> = try {
        val adminUid = requireActiveAdmin()
        if (staff.id.isBlank()) throw IllegalArgumentException("Staff ID is required.")
        if (staff.id == adminUid) {
            throw SecurityException("Administrators cannot modify their own role here.")
        }
        if (staff.role !in RolePermissions.assignableStaffRoles) {
            throw SecurityException("Staff role cannot be escalated to ADMIN from this screen.")
        }

        val updates = mapOf(
            "name" to staff.name.trim(),
            "phoneNumber" to staff.phoneNumber.trim(),
            "position" to staff.position.trim(),
            "role" to staff.role.name
        )
        usersCollection.document(staff.id).update(updates).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun toggleStaffStatus(staffId: String, isActive: Boolean): Result<Unit> = try {
        val adminUid = requireActiveAdmin()
        if (staffId == adminUid) {
            throw SecurityException("Administrators cannot deactivate their own account.")
        }
        usersCollection.document(staffId).update("isActive", isActive).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun logActivity(
        userId: String,
        userName: String,
        userRole: String,
        action: String,
        details: String
    ): Result<Unit> = try {
        val docRef = logsCollection.document()
        val log = ActivityLog(
            id = docRef.id,
            userId = userId,
            userName = userName,
            userRole = userRole,
            action = action,
            details = details,
            timestamp = System.currentTimeMillis()
        )
        docRef.set(log).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override fun getActivityLogs(): Flow<List<ActivityLog>> = callbackFlow {
        val listener = logsCollection
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val logs = snapshot?.documents?.mapNotNull { doc ->
                    runCatching { doc.toObject(ActivityLog::class.java)?.copy(id = doc.id) }.getOrNull()
                } ?: emptyList()
                trySend(logs)
            }
        awaitClose { listener.remove() }
    }
}
