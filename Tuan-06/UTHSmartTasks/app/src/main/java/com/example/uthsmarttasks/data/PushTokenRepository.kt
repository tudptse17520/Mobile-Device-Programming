package com.example.uthsmarttasks.data

import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await

class PushTokenRepository {
    suspend fun getToken(): String = FirebaseMessaging.getInstance().token.await()
}
