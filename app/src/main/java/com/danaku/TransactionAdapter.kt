package com.danaku

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.danaku.databinding.ItemTransactionBinding

class TransactionAdapter(
    private var transactions: List<Transaction>,
    private var categoryMap: Map<String, String>,
    private val onEditClick: (Transaction) -> Unit,
    private val onDeleteClick: (Transaction) -> Unit
) : RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder>() {

    fun updateData(newTransactions: List<Transaction>, newCategoryMap: Map<String, String>) {
        this.transactions = newTransactions
        this.categoryMap = newCategoryMap
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder {
        val binding = ItemTransactionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TransactionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        holder.bind(transactions[position])
    }

    override fun getItemCount(): Int = transactions.size

    inner class TransactionViewHolder(private val binding: ItemTransactionBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(transaction: Transaction) {
            val context = binding.root.context
            binding.tvTransactionTitle.text = transaction.title
            binding.tvCategoryName.text = categoryMap[transaction.categoryId] ?: "Kategori"
            binding.tvTransactionDate.text = FormatUtils.formatDate(transaction.dateMillis)

            val formattedAmount = FormatUtils.formatRupiah(transaction.amount)
            if (transaction.type == TransactionType.INCOME) {
                binding.tvTransactionAmount.text = "+ $formattedAmount"
                binding.tvTransactionAmount.setTextColor(ContextCompat.getColor(context, R.color.neon_green))
            } else {
                binding.tvTransactionAmount.text = "- $formattedAmount"
                binding.tvTransactionAmount.setTextColor(ContextCompat.getColor(context, R.color.expense_red))
            }

            binding.btnEdit.setOnClickListener { onEditClick(transaction) }
            binding.btnDelete.setOnClickListener { onDeleteClick(transaction) }
        }
    }
}
