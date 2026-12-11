package com.example.avenidodentalclinic.domain.repository

import com.example.avenidodentalclinic.domain.model.Notification
import kotlinx.coroutines.flow.Flow

interface NotificationRepository {
    fun getNotifications(): Flow<List<Notification>>
    suspend fun markAsRead(notificationId: String): Result<Unit>
    suspend fun deleteNotification(notificationId: String): Result<Unit>
    fun getUnreadCount(): Flow<Int>
}
