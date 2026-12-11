package com.example.avenidodentalclinic.data.repository

import com.example.avenidodentalclinic.domain.model.User
import com.example.avenidodentalclinic.domain.model.UserRole
import com.example.avenidodentalclinic.domain.repository.AuthRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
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
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val firebaseUser = auth.currentUser
            if (firebaseUser == null) {
                trySend(null)
            } else {
                firestore.collection("users").document(firebaseUser.uid).get()
                    .addOnSuccessListener { doc ->
                        val user = doc.toObject(User::class.java)?.copy(id = firebaseUser.uid)
                            ?: User(id = firebaseUser.uid, email = firebaseUser.email ?: "", role = UserRole.STAFF)
                        trySend(user)
                    }
                    .addOnFailureListener {
                        trySend(User(id = firebaseUser.uid, email = firebaseUser.email ?: "", role = UserRole.STAFF))
                    }
            }
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override suspend fun login(email: String, password: String): Result<Unit> = try {
        val authResult = auth.signInWithEmailAndPassword(email, password).await()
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
        val result = auth.createUserWithEmailAndPassword(email, password).await()
        val uid = result.user?.uid ?: throw Exception("User ID not found")
        
        val user = User(id = uid, name = name, email = email, role = role)
        firestore.collection("users").document(uid).set(user).await()
        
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
        if (roleStr != null) UserRole.valueOf(roleStr) else null
    } catch (e: Exception) {
        null
    }
}
