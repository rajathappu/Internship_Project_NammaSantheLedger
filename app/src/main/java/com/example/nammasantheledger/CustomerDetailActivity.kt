package com.example.nammasantheledger

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class CustomerDetailActivity : AppCompatActivity() {
    private lateinit var viewModel: LedgerViewModel
    private var customerId: Int = -1
    private var customerName: String = ""
    private var customerPhone: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_customer_detail)

        // 1. Get Data from Intent
        customerId = intent.getIntExtra("CUST_ID", -1)
        customerName = intent.getStringExtra("CUST_NAME") ?: "Customer"
        customerPhone = intent.getStringExtra("CUST_PHONE") ?: ""

        viewModel = ViewModelProvider(this).get(LedgerViewModel::class.java)

        // 2. Initialize Views
        val tvName = findViewById<TextView>(R.id.tvDetName)
        val tvPhone = findViewById<TextView>(R.id.tvDetPhone)
        val tvBalance = findViewById<TextView>(R.id.tvDetBalance)
        val rv = findViewById<RecyclerView>(R.id.rvHistory)

        tvName.text = customerName
        tvPhone.text = customerPhone

        // 3. Setup RecyclerView
        val adapter = TransactionAdapter(emptyList())
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        // 4. OBSERVERS - This makes the "Total Pending" update automatically

        // Observe History List
        viewModel.getTransactionsForCustomer(customerId).observe(this) { list ->
            adapter.updateList(list)
        }

        // Observe Specific Customer Balance
        viewModel.getCustomerBalance(customerId).observe(this) { balance ->
            tvBalance.text = "₹ ${balance ?: 0.0}"
        }

        // 5. BUTTON LISTENERS
        findViewById<Button>(R.id.btnDetUdari).setOnClickListener {
            showTransactionInputDialog("CREDIT")
        }

        findViewById<Button>(R.id.btnDetPaid).setOnClickListener {
            showTransactionInputDialog("PAYMENT")
        }

        findViewById<Button>(R.id.btnDetRemind).setOnClickListener {
            sendWhatsAppReminder(tvBalance.text.toString())
        }
    }

    private fun showTransactionInputDialog(type: String) {
        val builder = AlertDialog.Builder(this)
        builder.setTitle(if (type == "CREDIT") "Add New Udari" else "Record Payment")

        // Create a layout for the dialog to add padding
        val container = LinearLayout(this)
        container.orientation = LinearLayout.VERTICAL
        val lp = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        lp.setMargins(50, 20, 50, 10)

        val input = EditText(this)
        input.hint = "Enter Amount (₹)"
        input.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        input.layoutParams = lp
        container.addView(input)
        builder.setView(container)

        // Inside CustomerDetailActivity showTransactionInputDialog
        builder.setPositiveButton("Save") { _, _ ->
            val amount = input.text.toString().toDoubleOrNull() ?: 0.0
            if (amount > 0) {
                viewModel.addTransaction(customerId, amount, type) // ViewModel handles Dual-Sync
                Toast.makeText(this, "Saved to Cloud & Local!", Toast.LENGTH_SHORT).show()
            }
        }
        builder.setNegativeButton("Cancel", null)
        builder.show()
    }

    private fun sendWhatsAppReminder(currentBalance: String) {
        try {
            val msg = "Namaskara $customerName, your pending balance in Namma Santhe Ledger is $currentBalance. Please clear it when you visit the Santhe next. Dhanyavadagalu!"
            val intent = Intent(Intent.ACTION_VIEW)
            intent.data = Uri.parse("https://api.whatsapp.com/send?phone=91$customerPhone&text=$msg")
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "WhatsApp not installed", Toast.LENGTH_SHORT).show()
        }
    }
}