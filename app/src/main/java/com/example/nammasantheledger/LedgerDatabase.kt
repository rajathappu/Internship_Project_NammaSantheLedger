package com.example.nammasantheledger

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.room.*

@Dao
interface LedgerDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User)

    @Update suspend fun updateUser(user: User)

    @Query("SELECT * FROM users WHERE id = :id")
    fun getUserById(id: String): LiveData<User?>

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun getUserByIdSynchronous(userId: String): User?

    @Insert suspend fun insertCustomer(customer: Customer)
    @Insert suspend fun insertTransaction(transaction: Transaction)

    // DASHBOARD STATS
    @Query("SELECT COUNT(*) FROM customers WHERE ownerId = :userId")
    fun getTotalCustomers(userId: String): LiveData<Int>

    @Query("SELECT SUM(CASE WHEN type = 'CREDIT' THEN amount ELSE -amount END) FROM transactions WHERE ownerId = :userId")
    fun getTotalOutstanding(userId: String): LiveData<Double?>

    @Query("SELECT SUM(amount) FROM transactions WHERE ownerId = :userId AND type = 'CREDIT' AND date >= :todayStart")
    fun getTodaySales(userId: String, todayStart: Long): LiveData<Double?>

    @Query("SELECT SUM(amount) FROM transactions WHERE ownerId = :userId AND type = 'PAYMENT' AND date >= :todayStart")
    fun getPaidToday(userId: String, todayStart: Long): LiveData<Double?>

    // --- REPORT QUERIES (FIXES THE COMPILATION ERRORS) ---
    @Query("SELECT SUM(amount) FROM transactions WHERE ownerId = :userId AND type = 'CREDIT' AND date BETWEEN :startTime AND :endTime")
    fun getSalesInRange(userId: String, startTime: Long, endTime: Long): LiveData<Double?>

    @Query("SELECT SUM(amount) FROM transactions WHERE ownerId = :userId AND type = 'PAYMENT' AND date BETWEEN :startTime AND :endTime")
    fun getPaidInRange(userId: String, startTime: Long, endTime: Long): LiveData<Double?>

    // LIST QUERIES
    @Query("""
        SELECT c.id, c.name, c.phone, 
        SUM(CASE WHEN t.type = 'CREDIT' THEN t.amount ELSE -t.amount END) as balance,
        MAX(t.date) as lastTransaction
        FROM customers c
        LEFT JOIN transactions t ON c.id = t.customerId
        WHERE c.ownerId = :userId
        GROUP BY c.id ORDER BY c.name ASC
    """)
    fun getCustomerSummaries(userId: String): LiveData<List<CustomerSummary>>

    @Query("SELECT * FROM transactions WHERE customerId = :custId ORDER BY date DESC")
    fun getTransactionsByCustomer(custId: Int): LiveData<List<Transaction>>

    @Query("SELECT SUM(CASE WHEN type = 'CREDIT' THEN amount ELSE -amount END) FROM transactions WHERE customerId = :custId")
    fun getCustomerBalance(custId: Int): LiveData<Double?>

    @Query("DELETE FROM customers WHERE id = :customerId")
    suspend fun deleteCustomer(customerId: Int)

    @Query("DELETE FROM transactions WHERE customerId = :customerId")
    suspend fun deleteTransactionsByCustomer(customerId: Int)
}
@Database(entities = [Customer::class, Transaction::class, User::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ledgerDao(): LedgerDao
    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "santhe_ledger_db")
                    .fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}