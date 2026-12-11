package com.example.avenidodentalclinic.data.remote

import retrofit2.Response
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

interface SemaphoreApi {
    @FormUrlEncoded
    @POST("messages")
    suspend fun sendSms(
        @Field("apikey") apiKey: String,
        @Field("number") number: String,
        @Field("message") message: String,
        @Field("sendername") senderName: String? = null
    ): Response<List<SemaphoreMessage>>

    companion object {
        const val BASE_URL = "https://api.semaphore.co/api/v4/"
    }
}

data class SemaphoreMessage(
    val message_id: Long,
    val external_id: String?,
    val user_id: Long,
    val status: String,
    val network: String,
    val number: String,
    val message: String,
    val code: String?,
    val sender_name: String,
    val price: String,
    val timestamp: String
)
