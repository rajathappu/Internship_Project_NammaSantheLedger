package com.example.nammasantheledger

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.android.material.floatingactionbutton.FloatingActionButton

class MainActivity : AppCompatActivity() {
    private lateinit var viewModel: LedgerViewModel
    private lateinit var adapter: CustomerAdapter
    private lateinit var prefs: Prefs

    private var fullList: List<CustomerSummary> = emptyList()
    private var isBalanceHidden = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        prefs = Prefs(this)
        val userId = prefs.getUserId()
        if (userId.isEmpty()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_main)
        viewModel = ViewModelProvider(this).get(LedgerViewModel::class.java)

        // Initialize UI Views
        val rv = findViewById<RecyclerView>(R.id.rvCustomers)
        val tvTotalPending = findViewById<TextView>(R.id.tvTotalDues)
        val tvTotalCustomers = findViewById<TextView>(R.id.tvTotalCustomers)
        val tvTodaySales = findViewById<TextView>(R.id.tvTodaySales)
        val tvPaidToday = findViewById<TextView>(R.id.tvPaidToday)
        val tvShopName = findViewById<TextView>(R.id.tvShopName)
        val tvWelcome = findViewById<TextView>(R.id.tvWelcome)
        val etSearch = findViewById<EditText>(R.id.etSearch)
        val btnSettings = findViewById<ImageButton>(R.id.btnSettings)
        val btnPrivacy = findViewById<ImageView>(R.id.btnPrivacy)
        val btnAddCust = findViewById<Button>(R.id.btnAddCustomer)
        val btnReport = findViewById<FloatingActionButton>(R.id.btnFloatingReport)
        val ivHeader = findViewById<ImageView>(R.id.ivHeaderProfile)

        // Setup RecyclerView
        adapter = CustomerAdapter(
            emptyList(),
            onAddClick = { summary -> showTransactionDialog(summary) },
            onDeleteClick = { summary -> confirmDelete(summary) }
        )
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        // --- Data Observers ---

        viewModel.getUserById(userId).observe(this) { user ->
            user?.let {
                tvShopName.text = it.shopName
                tvWelcome.text = "Namaskara, ${it.name} 👋"

                if (!it.photoPath.isNullOrEmpty()) {
                    Glide.with(this)
                        .load(it.photoPath)
                        .circleCrop()
                        .error(android.R.drawable.ic_menu_gallery)
                        .into(ivHeader)
                }
            }
        }

        viewModel.totalOutstanding.observe(this) { total ->
            if (!isBalanceHidden) tvTotalPending.text = "₹ ${total ?: 0.0}"
        }

        viewModel.totalCustomers.observe(this) { count ->
            tvTotalCustomers.text = count?.toString() ?: "0"
        }

        viewModel.getTodaySales(userId).observe(this) { sales ->
            tvTodaySales.text = "₹ ${sales ?: 0.0}"
        }

        viewModel.getPaidToday(userId).observe(this) { paid ->
            tvPaidToday.text = "₹ ${paid ?: 0.0}"
        }

        viewModel.customerSummaries.observe(this) { summaries ->
            fullList = summaries
            adapter.updateList(summaries)
        }

        // --- Listeners ---

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val query = s.toString().lowercase()
                val filtered = fullList.filter { it.name.lowercase().contains(query) }
                adapter.updateList(filtered)
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        btnReport.setOnClickListener { startActivity(Intent(this, ReportActivity::class.java)) }
        btnSettings.setOnClickListener { startActivity(Intent(this, ProfileActivity::class.java)) }

        btnPrivacy.setOnClickListener {
            isBalanceHidden = !isBalanceHidden
            if (isBalanceHidden) {
                tvTotalPending.text = "₹ ****"
                btnPrivacy.setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            } else {
                tvTotalPending.text = "₹ ${viewModel.totalOutstanding.value ?: 0.0}"
                btnPrivacy.setImageResource(android.R.drawable.ic_menu_view)
            }
        }

        btnAddCust.setOnClickListener { showAddCustomerDialog() }
    }

    private fun showAddCustomerDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_customer, null)
        val dialog = AlertDialog.Builder(this).setView(dialogView).create()
        dialogView.findViewById<Button>(R.id.btnSaveCust).setOnClickListener {
            val name = dialogView.findViewById<EditText>(R.id.etName).text.toString()
            val phone = dialogView.findViewById<EditText>(R.id.etPhone).text.toString()
            if (name.isNotEmpty()) {
                viewModel.addCustomer(name, phone)
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun showTransactionDialog(summary: CustomerSummary) {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Update: ${summary.name}")
        val input = EditText(this)
        input.inputType = android.text.InputType.TYPE_CLASS_NUMBER
        input.hint = "Enter Amount"
        builder.setView(input)

        builder.setPositiveButton("Add Udari") { _, _ ->
            val amt = input.text.toString().toDoubleOrNull() ?: 0.0
            if (amt > 0) {
                viewModel.addTransaction(summary.id, amt, "CREDIT")
                sendWhatsApp(summary.phone, amt)
            }
        }
        builder.setNegativeButton("Paid Back") { _, _ ->
            val amt = input.text.toString().toDoubleOrNull() ?: 0.0
            if (amt > 0) viewModel.addTransaction(summary.id, amt, "PAYMENT")
        }
        builder.show()
    }

    private fun confirmDelete(summary: CustomerSummary) {
        AlertDialog.Builder(this)
            .setTitle("Delete?")
            .setMessage("Remove ${summary.name} and all data?")
            .setPositiveButton("Delete") { _, _ -> viewModel.deleteCustomerWithData(summary.id) }
            .setNegativeButton("Cancel", null).show()
    }

    private fun sendWhatsApp(phone: String, amt: Double) {
        try {
            val msg = "Namaskara, your Udari of ₹$amt was recorded in Namma Santhe Ledger."
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?phone=91$phone&text=$msg")))
        } catch (e: Exception) { Toast.makeText(this, "WhatsApp not installed", Toast.LENGTH_SHORT).show() }
    }
}