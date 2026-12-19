package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.Bill
import com.example.data.model.BudgetConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FinanceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing cloud data.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("Signed-in account changed; refusing cross-account write.")
        }
        return uid
    }

    private fun billsCollection(userId: String) =
        db.collection("users").document(userId).collection("bills")

    private fun budgetDocument(userId: String) =
        db.collection("users").document(userId).collection("config").document(BUDGET_DOC_ID)

    fun observeBills(userId: String): Flow<List<Bill>> {
        val path = "users/$userId/bills"
        return billsCollection(userId)
            .orderBy("orderIndex", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Bill::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeBudgetConfig(userId: String): Flow<BudgetConfig?> {
        val path = "users/$userId/config/$BUDGET_DOC_ID"
        return budgetDocument(userId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(BudgetConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(exceptionToLog, OperationType.GET, path)
                }
                throw error
            }
    }

    suspend fun addBill(
        userId: String,
        name: String,
        amount: Double,
        orderIndex: Int,
        isSavings: Boolean,
        isLoan: Boolean,
        isSubscription: Boolean
    ): Result<Unit> {
        var docPath = "users/$userId/bills"
        return try {
            val uid = requireUserId(userId)
            val trimmedName = name.trim()
            require(trimmedName.length in 1..MAX_NAME_LENGTH) {
                "Title must be between 1 and $MAX_NAME_LENGTH characters."
            }
            require(amount in 0.0..MAX_AMOUNT) {
                "Amount must be between 0 and 1,000,000,000."
            }
            require(orderIndex in 0..MAX_ORDER_INDEX) {
                "Order index is out of range."
            }

            val docRef = billsCollection(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "name" to trimmedName,
                "amount" to amount,
                "orderIndex" to orderIndex,
                "isSavings" to isSavings,
                "isLoan" to isLoan,
                "isSubscription" to isSubscription,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateBill(userId: String, bill: Bill): Result<Unit> {
        val docPath = "users/$userId/bills/${bill.id}"
        return try {
            val uid = requireUserId(userId)
            require(bill.id.isNotBlank()) { "Bill ID must not be blank for update." }
            val trimmedName = bill.name.trim()
            require(trimmedName.length in 1..MAX_NAME_LENGTH) {
                "Title must be between 1 and $MAX_NAME_LENGTH characters."
            }
            require(bill.amount in 0.0..MAX_AMOUNT) {
                "Amount must be between 0 and 1,000,000,000."
            }

            billsCollection(uid).document(bill.id).update(
                mapOf(
                    "name" to trimmedName,
                    "amount" to bill.amount,
                    "isSavings" to bill.isSavings,
                    "isLoan" to bill.isLoan,
                    "isSubscription" to bill.isSubscription,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBill(userId: String, billId: String): Result<Unit> {
        val docPath = "users/$userId/bills/$billId"
        return try {
            val uid = requireUserId(userId)
            require(billId.isNotBlank()) { "Bill ID must not be blank for delete." }
            billsCollection(uid).document(billId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reorderBills(userId: String, orderedBills: List<Bill>): Result<Unit> {
        val path = "users/$userId/bills"
        return try {
            val uid = requireUserId(userId)
            require(orderedBills.size <= MAX_ORDER_INDEX + 1) { "Too many items to reorder." }
            val colRef = billsCollection(uid)
            db.runBatch { batch ->
                orderedBills.forEachIndexed { index, bill ->
                    if (bill.id.isNotBlank()) {
                        batch.update(
                            colRef.document(bill.id),
                            mapOf(
                                "orderIndex" to index,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSalary(userId: String, salary: Double): Result<Unit> {
        val docPath = "users/$userId/config/$BUDGET_DOC_ID"
        return try {
            val uid = requireUserId(userId)
            require(salary in 0.0..MAX_AMOUNT) {
                "Income must be between 0 and 1,000,000,000."
            }
            val docRef = budgetDocument(uid)
            db.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)
                if (!snapshot.exists()) {
                    transaction.set(
                        docRef,
                        mapOf(
                            "salary" to salary,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    transaction.update(
                        docRef,
                        mapOf(
                            "salary" to salary,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        const val BUDGET_DOC_ID = "budget"
        const val MAX_NAME_LENGTH = 100
        const val MAX_AMOUNT = 1_000_000_000.0
        const val MAX_ORDER_INDEX = 10_000
    }
}
