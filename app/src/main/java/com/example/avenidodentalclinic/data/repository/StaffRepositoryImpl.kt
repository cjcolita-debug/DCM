package com.example.avenidodentalclinic.data.repository

import com.example.avenidodentalclinic.domain.model.ActivityLog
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
    private val firestore: FirebaseFirestore
) : StaffRepository {

    private val usersCollection = firestore.collection("users")
    private val logsCollection = firestore.collection("activity_logs")

    override fun getStaffAccounts(): Flow<List<User>> = callbackFlow {
        val listener = usersCollection
            .whereIn("role", listOf(UserRole.STAFF.name, UserRole.DENTIST.name, UserRole.RECEPTIONIST.name))
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val staffList = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(User::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(staffList)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun createStaffAccount(
        name: String,
        email: String,
        password: String,
        phoneNumber: String,
        position: String
    ): Result<Unit> = try {
        // Create user using a secondary FirebaseApp instance to avoid logging out current Admin
        val context = FirebaseApp.getInstance().applicationContext
        val secondaryApp = try {
            FirebaseApp.getInstance("SecondaryApp")
        } catch (e: Exception) {
            FirebaseApp.initializeApp(context, FirebaseApp.getInstance().options, "SecondaryApp")
        }
        val secondaryAuth = FirebaseAuth.getInstance(secondaryApp)

        val createResult = secondaryAuth.createUserWithEmailAndPassword(email, password).await()
        val uid = createResult.user?.uid ?: throw Exception("Failed to generate user ID")
        secondaryAuth.signOut()

        val newUser = User(
            id = uid,
            name = name,
            email = email,
            phoneNumber = phoneNumber,
            position = position,
            role = UserRole.STAFF,
            isActive = true,
            createdAt = System.currentTimeMillis()
        )

        usersCollection.document(uid).set(newUser).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updateStaffAccount(staff: User): Result<Unit> = try {
        usersCollection.document(staff.id).set(staff).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun toggleStaffStatus(staffId: String, isActive: Boolean): Result<Unit> = try {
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
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val logs = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(ActivityLog::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(logs)
            }
        awaitClose { listener.remove() }
    }
}
