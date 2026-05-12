package com.example.nammasantheledger

import android.content.Intent
import android.graphics.Color
import android.view.*
import android.widget.*
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

class CustomerAdapter(
    private var list: List<CustomerSummary>,
    private val onAddClick: (CustomerSummary) -> Unit,
    private val onDeleteClick: (CustomerSummary) -> Unit
) : RecyclerView.Adapter<CustomerAdapter.ViewHolder>() {

    class ViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        val name: TextView = v.findViewById(R.id.tvCustName)
        val detail: TextView = v.findViewById(R.id.tvCustDetail)
        val status: View = v.findViewById(R.id.statusColor)
        val btnAdd: Button = v.findViewById(R.id.btnQuickAdd)
        val btnDelete: ImageButton = v.findViewById(R.id.btnDeleteCust)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_customer, parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]
        holder.name.text = item.name

        val balance = item.balance ?: 0.0
        val dateStr = if (item.lastTransaction != null) {
            SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(item.lastTransaction))
        } else {
            "No activity"
        }
        holder.detail.text = "₹$balance pending • $dateStr"

        // Color Indicator Logic
        when {
            balance > 500 -> holder.status.setBackgroundColor(Color.RED)
            balance > 0 -> holder.status.setBackgroundColor(Color.parseColor("#FFC107")) // Yellow
            else -> holder.status.setBackgroundColor(Color.parseColor("#4CAF50")) // Green
        }

        // 1. QUICK ADD UDARI BUTTON
        holder.btnAdd.setOnClickListener { onAddClick(item) }

        // 2. DELETE CUSTOMER BUTTON
        holder.btnDelete.setOnClickListener { onDeleteClick(item) }

        // 3. OPEN DETAIL PAGE (Click anywhere on the card)
        holder.itemView.setOnClickListener {
            val context = holder.itemView.context
            val intent = Intent(context, CustomerDetailActivity::class.java).apply {
                putExtra("CUST_ID", item.id)
                putExtra("CUST_NAME", item.name)
                putExtra("CUST_PHONE", item.phone)
            }
            context.startActivity(intent)
        }
    }

    override fun getItemCount() = list.size

    fun updateList(newList: List<CustomerSummary>) {
        list = newList
        notifyDataSetChanged()
    }
}