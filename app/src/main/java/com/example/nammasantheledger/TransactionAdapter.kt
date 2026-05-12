package com.example.nammasantheledger

import android.graphics.Color
import android.view.*
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

class TransactionAdapter(private var list: List<Transaction>) : RecyclerView.Adapter<TransactionAdapter.VH>() {
    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val date = v.findViewById<TextView>(R.id.tvTransDate)
        val type = v.findViewById<TextView>(R.id.tvTransType)
        val amt = v.findViewById<TextView>(R.id.tvTransAmount)
    }
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VH(LayoutInflater.from(parent.context).inflate(R.layout.item_transaction, parent, false))
    override fun onBindViewHolder(holder: VH, position: Int) {
        val t = list[position]
        holder.date.text = SimpleDateFormat("dd MMM, hh:mm a").format(Date(t.date))
        holder.type.text = if (t.type == "CREDIT") "Udari" else "Payment"
        holder.amt.text = "₹${t.amount}"
        holder.amt.setTextColor(if (t.type == "CREDIT") Color.RED else Color.parseColor("#4CAF50"))
    }
    override fun getItemCount() = list.size
    fun updateList(newList: List<Transaction>) { list = newList; notifyDataSetChanged() }
}