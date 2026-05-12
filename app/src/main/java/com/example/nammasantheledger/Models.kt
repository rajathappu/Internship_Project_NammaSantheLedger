package com.example.nammasantheledger

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey val id: String,
    val name: String,
    val shopName: String,
    val phone: String,
    val pin: String,
    val village: String,
    val upiId: String? = null,
    val photoPath: String? = null
)

@Entity(tableName = "customers")
data class Customer(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val ownerId: String, // Links to User Phone
    val name: String,
    val phone: String
)

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val tId: Int = 0,
    val ownerId: String, // Links to User Phone
    val customerId: Int, // Links to local Customer ID
    val amount: Double,
    val type: String, // "CREDIT" or "PAYMENT"
    val date: Long = System.currentTimeMillis()
)

data class CustomerSummary(
    val id: Int,
    val name: String,
    val phone: String,
    val balance: Double?,
    val lastTransaction: Long?
)