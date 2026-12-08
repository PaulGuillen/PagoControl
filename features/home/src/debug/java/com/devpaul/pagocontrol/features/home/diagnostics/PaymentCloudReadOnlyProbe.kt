package com.devpaul.pagocontrol.features.home.diagnostics

import android.content.Context
import androidx.room.Room
import com.devpaul.pagocontrol.features.home.data.datasource.local.PaymentDatabase
import com.devpaul.pagocontrol.features.home.data.mapper.FirestorePaymentCodec
import com.devpaul.pagocontrol.features.home.data.datasource.remote.FirebasePaymentCloudStore
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

object PaymentCloudReadOnlyProbe {
    suspend fun verify(context: Context, firestore: FirebaseFirestore, ownerId: String): Int = withTimeout(45_000) {
        val documents = firestore.collection("users").document(ownerId).collection("payments")
            .orderBy("revision").limit(20).get(Source.SERVER).await()
        println("Firebase verification: server_response=${!documents.metadata.isFromCache}, sample_count=${documents.size()}")
        check(!documents.metadata.isFromCache) { "Server response required" }
        check(!documents.isEmpty) { "No remote movements available to verify restoration" }
        val rows = documents.documents.map { document ->
            FirestorePaymentCodec.decode(ownerId, document.id, requireNotNull(document.data))
        }
        val database = Room.inMemoryDatabaseBuilder(context, PaymentDatabase::class.java).build()
        try {
            val dao = database.notifications()
            dao.applyRemotePage(ownerId, rows, rows.maxOf { it.remoteRevision })
            rows.forEach { row -> check(dao.find(row.id, ownerId) == row) { "Isolated restoration mismatch" } }
        } finally {
            database.close()
        }
        FirebasePaymentCloudStore.verifyAccountIsolation(firestore)
        rows.size
    }
}
