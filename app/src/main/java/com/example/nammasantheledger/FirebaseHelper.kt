package com.example.nammasantheledger

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class FirebaseHelper {
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val userId = auth.currentUser?.uid ?: ""

    // 1. Save/Update User Profile
    fun saveUserProfile(user: User, onComplete: (Boolean) -> Unit) {
        db.collection("users").document(userId).set(user)
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }

    // 2. Add Transaction
    fun addTransaction(transaction: Transaction) {
        val docRef = db.collection("users").document(userId)
            .collection("transactions").document()

        docRef.set(transaction.copy(tId = 0)) // Firestore generates IDs automatically
    }

    // 3. Get Real-time Customer Ledger
    fun getCustomerTransactions(customerId: Int, onResult: (List<Transaction>) -> Unit) {
        db.collection("users").document(userId)
            .collection("transactions")
            .whereEqualTo("customerId", customerId)
            .orderBy("date", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, _ ->
                val list = snapshot?.toObjects(Transaction::class.java) ?: emptyList()
                onResult(list)
            }
    }
}