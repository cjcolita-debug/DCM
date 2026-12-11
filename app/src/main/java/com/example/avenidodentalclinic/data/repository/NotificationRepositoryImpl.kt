package com.example.avenidodentalclinic.data.repository

import com.example.avenidodentalclinic.domain.model.Notification
import com.example.avenidodentalclinic.domain.repository.NotificationRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class NotificationRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : NotificationRepository {

    private val collection = firestore.collection("notifications")

    override fun getNotifications(): Flow<List<Notification>> = callbackFlow {
        val listener = collection
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                val notifications = snapshot?.documents?.mapNotNull { doc ->
                    runCatching { doc.toObject(Notification::class.java)?.copy(id = doc.id) }.getOrNull()
                } ?: emptyList()
                trySend(notifications)
            }
        awaitClose { listener.remove() }
    }

    override suspend fun addNotification(notification: Notification): Result<Unit> = try {
        val docRef = collection.document()
        val newNotification = notification.copy(id = docRef.id)
        docRef.set(newNotification).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun markAsRead(notificationId: String): Result<Unit> = try {
        collection.document(notificationId)
            .update("read", true).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun markAllAsRead(): Result<Unit> = try {
        val unreadDocs = collection.whereEqualTo("read", false).get().await()
        if (!unreadDocs.isEmpty) {
            val batch = firestore.batch()
            unreadDocs.documents.forEach { doc ->
                batch.update(doc.reference, "read", true)
            }
            batch.commit().await()
        }
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun deleteNotification(notificationId: String): Result<Unit> = try {
        collection.document(notificationId).delete().await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override fun getUnreadCount(): Flow<Int> = callbackFlow {
        val listener = collection
            .whereEqualTo("read", false)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                trySend(snapshot?.size() ?: 0)
            }
        awaitClose { listener.remove() }
    }
}
