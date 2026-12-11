package com.example.avenidodentalclinic.data.repository

import android.util.Log
import com.example.avenidodentalclinic.BuildConfig
import com.example.avenidodentalclinic.data.remote.SemaphoreApi
import com.example.avenidodentalclinic.domain.repository.SmsRepository
import com.example.avenidodentalclinic.domain.repository.SmsStatus
import javax.inject.Inject

class SmsRepositoryImpl @Inject constructor(
    private val semaphoreApi: SemaphoreApi
) : SmsRepository {

    override suspend fun sendSms(number: String, message: String): Result<SmsStatus> = try {
        val apiKey = BuildConfig.SEMAPHORE_API_KEY
        val senderName = BuildConfig.SEMAPHORE_SENDER_NAME.ifBlank { null }
        
        // Format number: 09171234567 -> 639171234567
        val formattedNumber = formatPhilippineNumber(number)
        
        Log.d("SMS", "SMS START")
        Log.d("SMS", "Recipient: $formattedNumber")
        Log.d("SMS", "Sender: ${senderName ?: "Semaphore (Default)"}")
        
        if (apiKey.isBlank()) {
            Log.e("SMS", "SMS FAILED: Semaphore API key is empty")
            throw Exception("Semaphore API key is not configured")
        }

        val response = semaphoreApi.sendSms(
            apiKey = apiKey,
            number = formattedNumber,
            message = message,
            senderName = senderName
        )
        
        Log.d("SMS", "Semaphore response code: ${response.code()}")
        
        if (response.isSuccessful) {
            val body = response.body()
            Log.d("SMS", "Semaphore response body: $body")
            
            val status = body?.firstOrNull()?.status
            when (status?.lowercase()) {
                "pending" -> {
                    Log.d("SMS", "SMS QUEUED")
                    Result.success(SmsStatus.QUEUED)
                }
                else -> {
                    Log.d("SMS", "SMS SUCCESS")
                    Result.success(SmsStatus.SUCCESS)
                }
            }
        } else {
            val errorBody = response.errorBody()?.string()
            Log.e("SMS", "SMS FAILED: HTTP ${response.code()} - $errorBody")
            Result.failure(Exception("HTTP ${response.code()}: $errorBody"))
        }
    } catch (e: Exception) {
        Log.e("SMS", "SMS FAILED: ${e.message}", e)
        Result.failure(e)
    }

    private fun formatPhilippineNumber(number: String): String {
        val cleanNumber = number.filter { it.isDigit() }
        return when {
            (cleanNumber.startsWith("0") && cleanNumber.length == 11) -> "63${cleanNumber.substring(1)}"
            (cleanNumber.startsWith("63") && cleanNumber.length == 12) -> cleanNumber
            cleanNumber.length == 10 -> "63$cleanNumber"
            else -> cleanNumber
        }
    }
}
