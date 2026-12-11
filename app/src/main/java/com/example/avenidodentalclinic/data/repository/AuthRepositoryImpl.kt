package com.example.avenidodentalclinic.data.repository

import com.example.avenidodentalclinic.domain.model.User
import com.example.avenidodentalclinic.domain.model.UserRole
import com.example.avenidodentalclinic.domain.repository.AuthRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : AuthRepository {

    override val currentUser: Flow<User?> = callbackFlow {
        var userDocListener: ListenerRegistration? = null

        val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            userDocListener?.remove()
            userDocListener = null

            val firebaseUser = firebaseAuth.currentUser
            if (firebaseUser == null) {
                trySend(null)
            } else {
                userDocListener = firestore.collection("users").document(firebaseUser.uid)
                    .addSnapshotListener { doc, error ->
                        if (error != null) {
                            trySend(
                                User(
                                    id = firebaseUser.uid,
                                    name = firebaseUser.displayName ?: "",
                                    email = firebaseUser.email ?: "",
                                    role = UserRole.STAFF
                                )
                            )
                            return@addSnapshotListener
                        }

                        if (doc != null && doc.exists()) {
                            val isActive = doc.getBoolean("isActive") ?: true
                            if (!isActive) {
                                firebaseAuth.signOut()
                                trySend(null)
                                return@addSnapshotListener
                            }
                            val parsedRole = doc.getString("role")?.let { roleStr ->
                                runCatching { UserRole.valueOf(roleStr) }.getOrNull()
                            } ?: UserRole.STAFF
                            val user = User(
                                id = firebaseUser.uid,
                                name = doc.getString("name") ?: firebaseUser.displayName ?: "",
                                email = doc.getString("email") ?: firebaseUser.email ?: "",
                                phoneNumber = doc.getString("phoneNumber") ?: "",
                                position = doc.getString("position") ?: "",
                                role = parsedRole,
                                isActive = isActive,
                                createdAt = doc.getLong("createdAt") ?: 0L
                            )
                            trySend(user)
                        } else {
                            trySend(
                                User(
                                    id = firebaseUser.uid,
                                    name = firebaseUser.displayName ?: "",
                                    email = firebaseUser.email ?: "",
                                    role = UserRole.STAFF
                                )
                            )
                        }
                    }
            }
        }

        auth.addAuthStateListener(authListener)
        awaitClose {
            userDocListener?.remove()
            auth.removeAuthStateListener(authListener)
        }
    }

    override suspend fun login(email: String, password: String): Result<Unit> = try {
        val authResult = auth.signInWithEmailAndPassword(email.trim(), password).await()
        val uid = authResult.user?.uid ?: throw Exception("User not found")
        val doc = firestore.collection("users").document(uid).get().await()
        val isActive = doc.getBoolean("isActive") ?: true
        if (!isActive) {
            auth.signOut()
            throw Exception("This staff account has been deactivated. Please contact the Admin.")
        }
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun register(
        name: String,
        email: String,
        password: String,
        role: UserRole
    ): Result<Unit> = try {
        if (!com.example.avenidodentalclinic.domain.model.RolePermissions.canSelfRegisterAs(role)) {
            throw SecurityException("Administrator accounts cannot be created through public registration.")
        }
        val cleanEmail = email.trim()
        val cleanName = name.trim()
        val result = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
        val uid = result.user?.uid ?: throw Exception("User ID not found")

        val user = User(
            id = uid,
            name = cleanName,
            email = cleanEmail,
            position = role.name.lowercase().replaceFirstChar { it.uppercase() },
            role = role,
            isActive = true,
            createdAt = System.currentTimeMillis()
        )
        firestore.collection("users").document(uid).set(user).await()

        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> = try {
        auth.sendPasswordResetEmail(email.trim()).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun logout() {
        auth.signOut()
    }

    override suspend fun getCurrentUserRole(): UserRole? = try {
        val uid = auth.currentUser?.uid ?: return null
        val doc = firestore.collection("users").document(uid).get().await()
        val roleStr = doc.getString("role")
        if (roleStr != null) runCatching { UserRole.valueOf(roleStr) }.getOrNull() else null
    } catch (e: Exception) {
        null
    }
}
