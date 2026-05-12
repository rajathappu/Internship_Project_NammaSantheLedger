package com.example.nammasantheledger

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider

class ReportActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_report)

        val viewModel = ViewModelProvider(this).get(LedgerViewModel::class.java)
        val userId = Prefs(this).getUserId() // This is a String

        val tvYestSales = findViewById<TextView>(R.id.tvYesterdaySales)
        val tvYestPaid = findViewById<TextView>(R.id.tvYesterdayPaid)
        val tvWeekSales = findViewById<TextView>(R.id.tvWeeklySales)
        val btnBack = findViewById<Button>(R.id.btnBackToDash)

        // 1. Fetch Yesterday's Sales
        viewModel.getYesterdaySales(userId).observe(this) { sales: Double? ->
            tvYestSales.text = "Total Sales: ₹${sales ?: 0.0}"
        }

        // 2. Fetch Yesterday's Collections
        viewModel.getYesterdayPaid(userId).observe(this) { paid: Double? ->
            tvYestPaid.text = "Cash Collected: ₹${paid ?: 0.0}"
        }

        // 3. Fetch Weekly Total
        viewModel.getWeeklySales(userId).observe(this) { weekly: Double? ->
            tvWeekSales.text = "Total Sales: ₹${weekly ?: 0.0}"
        }

        btnBack.setOnClickListener { finish() }
    }
}