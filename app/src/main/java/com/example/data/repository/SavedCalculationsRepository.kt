package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.SavedCalculation
import com.example.data.model.SavedCalculationInput
import com.example.data.util.FirestoreErrorHandler
import com.example.data.util.OperationType
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Private per-user repository backed by Firestore at:
 * /users/{userId}/saved_calculations/{calcId}
 */
class SavedCalculationsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        Firebase.auth
    )

    companion object {
        const val MAX_TITLE_LENGTH = 120
        const val MAX_PRIMARY_LENGTH = 120
        const val MAX_SUMMARY_LENGTH = 600
        const val MAX_NOTE_LENGTH = 500
        const val MAX_DETAILS_LENGTH = 1500
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid ?: throw IllegalStateException("User is not authenticated")
    }

    private fun collectionRef(userId: String) =
        db.collection("users").document(userId).collection("saved_calculations")

    fun observeCalculations(userId: String): Flow<List<SavedCalculation>> = callbackFlow {
        val path = "users/$userId/saved_calculations"
        val query = collectionRef(userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)

        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path, auth)
                close(error)
                return@addSnapshotListener
            }

            val items = snapshot?.documents?.mapNotNull { doc ->
                val data = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: return@mapNotNull null
                SavedCalculation(
                    id = doc.id,
                    userId = data["userId"] as? String ?: userId,
                    type = data["type"] as? String ?: "",
                    title = data["title"] as? String ?: "",
                    primaryValue = data["primaryValue"] as? String ?: "",
                    summary = data["summary"] as? String ?: "",
                    note = data["note"] as? String ?: "",
                    detailsText = data["detailsText"] as? String ?: "",
                    createdAt = (data["createdAt"] as? Timestamp)?.toDate(),
                    updatedAt = (data["updatedAt"] as? Timestamp)?.toDate()
                )
            } ?: emptyList()

            trySend(items)
        }

        awaitClose { registration.remove() }
    }

    suspend fun saveCalculation(input: SavedCalculationInput): Result<String> {
        val pathPrefix = "users/{uid}/saved_calculations"
        return try {
            val uid = requireUserId()
            val cleanTitle = input.title.trim().take(MAX_TITLE_LENGTH)
            val cleanPrimary = input.primaryValue.trim().take(MAX_PRIMARY_LENGTH)
            val cleanSummary = input.summary.trim().take(MAX_SUMMARY_LENGTH)
            val cleanNote = input.note.trim().take(MAX_NOTE_LENGTH)
            val cleanDetails = input.detailsText.trim().take(MAX_DETAILS_LENGTH)

            require(cleanTitle.isNotEmpty()) { "عنوان الحساب مطلوب" }
            require(cleanPrimary.isNotEmpty()) { "النتيجة الأساسية مطلوبة" }
            require(cleanSummary.isNotEmpty()) { "ملخص الحساب مطلوب" }

            val docRef = collectionRef(uid).document()
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "type" to input.type.name,
                "title" to cleanTitle,
                "primaryValue" to cleanPrimary,
                "summary" to cleanSummary,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (cleanNote.isNotEmpty()) {
                payload["note"] = cleanNote
            }
            if (cleanDetails.isNotEmpty()) {
                payload["detailsText"] = cleanDetails
            }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, pathPrefix, auth)
            Result.failure(e)
        }
    }

    suspend fun updateTitleAndNote(
        calcId: String,
        newTitle: String,
        newNote: String
    ): Result<Unit> {
        var path = "users/{uid}/saved_calculations/$calcId"
        return try {
            val uid = requireUserId()
            require(calcId.isNotBlank()) { "معرّف الحساب غير صالح" }
            val cleanTitle = newTitle.trim().take(MAX_TITLE_LENGTH)
            val cleanNote = newNote.trim().take(MAX_NOTE_LENGTH)
            require(cleanTitle.isNotEmpty()) { "عنوان الحساب لا يمكن أن يكون فارغاً" }

            path = "users/$uid/saved_calculations/$calcId"
            val updates = hashMapOf<String, Any>(
                "title" to cleanTitle,
                "note" to cleanNote,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            collectionRef(uid).document(calcId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path, auth)
            Result.failure(e)
        }
    }

    suspend fun deleteCalculation(calcId: String): Result<Unit> {
        var path = "users/{uid}/saved_calculations/$calcId"
        return try {
            val uid = requireUserId()
            require(calcId.isNotBlank()) { "معرّف الحساب غير صالح" }
            path = "users/$uid/saved_calculations/$calcId"
            collectionRef(uid).document(calcId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, path, auth)
            Result.failure(e)
        }
    }
}
