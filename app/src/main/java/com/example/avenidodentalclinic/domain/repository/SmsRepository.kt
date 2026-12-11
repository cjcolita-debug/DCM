package com.example.avenidodentalclinic.domain.repository

enum class SmsStatus {
    SUCCESS,
    QUEUED,
    FAILED
}

interface SmsRepository {
    suspend fun sendSms(number: String, message: String): Result<SmsStatus>
}
