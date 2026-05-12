package com.example.nammasantheledger

import android.app.Application
import android.widget.Toast
import androidx.lifecycle.*
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.util.Calendar

class LedgerViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.getDatabase(application).ledgerDao()
    private val prefs = Prefs(application)
    private val userId = prefs.getUserId() // This is the phone number (e.g., +91 98622 41881)
    private val firestore = FirebaseFirestore.getInstance()

    val totalCustomers = dao.getTotalCustomers(userId)
    val totalOutstanding = dao.getTotalOutstanding(userId)
    val customerSummaries = dao.getCustomerSummaries(userId)

    fun getUserById(id: String) = dao.getUserById(id)
    fun getTodaySales(id: String) = dao.getTodaySales(id, getStartOfToday())
    fun getPaidToday(id: String) = dao.getPaidToday(id, getStartOfToday())

    // --- UPDATED SYNC LOGIC FOR SUB-COLLECTIONS ---

    fun addCustomer(name: String, phone: String) {
        viewModelScope.launch {
            // 1. Save to Local Room
            dao.insertCustomer(Customer(ownerId = userId, name = name, phone = phone))

            // 2. Save to Firebase Cloud (As sub-collection under the User)
            val cloudCustomer = hashMapOf(
                "ownerId" to userId,
                "name" to name,
                "phone" to phone
            )

            // This path creates: users -> [phone] -> customers -> [auto_id]
            firestore.collection("users").document(userId)
                .collection("customers").add(cloudCustomer)
                .addOnSuccessListener {
                    Toast.makeText(getApplication(), "Customer synced to Cloud!", Toast.LENGTH_SHORT).show()
                }
        }
    }

    fun addTransaction(custId: Int, amount: Double, type: String) {
        viewModelScope.launch {
            val ts = System.currentTimeMillis()

            // 1. Save to Local Room
            dao.insertTransaction(Transaction(ownerId = userId, customerId = custId, amount = amount, type = type, date = ts))

            // 2. Save to Firebase Cloud (As sub-collection under the User)
            val cloudTransaction = hashMapOf(
                "ownerId" to userId,
                "customerId" to custId,
                "amount" to amount,
                "type" to type,
                "date" to ts
            )

            // This path creates: users -> [phone] -> transactions -> [auto_id]
            firestore.collection("users").document(userId)
                .collection("transactions").add(cloudTransaction)
                .addOnSuccessListener {
                    Toast.makeText(getApplication(), "Transaction synced to Cloud!", Toast.LENGTH_SHORT).show()
                }
        }
    }
    // ... inside LedgerViewModel class ...

    fun getYesterdaySales(id: String): LiveData<Double?> {
        val startOfToday = getStartOfToday()
        val startOfYesterday = startOfToday - (24 * 60 * 60 * 1000)
        return dao.getSalesInRange(id, startOfYesterday, startOfToday)
    }

    fun getYesterdayPaid(id: String): LiveData<Double?> {
        val startOfToday = getStartOfToday()
        val startOfYesterday = startOfToday - (24 * 60 * 60 * 1000)
        return dao.getPaidInRange(id, startOfYesterday, startOfToday)
    }

    fun getWeeklySales(id: String): LiveData<Double?> {
        val sevenDaysAgo = getStartOfToday() - (7 * 24 * 60 * 60 * 1000)
        return dao.getSalesInRange(id, sevenDaysAgo, System.currentTimeMillis())
    }

    // Keep your existing helper functions below...
    private fun getStartOfToday(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
    fun getTransactionsForCustomer(custId: Int) = dao.getTransactionsByCustomer(custId)
    fun getCustomerBalance(custId: Int) = dao.getCustomerBalance(custId)
    fun deleteCustomerWithData(customerId: Int) {
        viewModelScope.launch {
            dao.deleteTransactionsByCustomer(customerId)
            dao.deleteCustomer(customerId)
        }
    }
}