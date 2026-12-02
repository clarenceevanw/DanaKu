package com.danaku

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.danaku.databinding.ItemRecentTransactionBinding

class RecentTransactionAdapter(
    private var transactions: List<Transaction>,
    private var categoryMap: Map<String, String>
) : RecyclerView.Adapter<RecentTransactionAdapter.RecentViewHolder>() {

    fun updateData(newTransactions: List<Transaction>, newCategoryMap: Map<String, String>) {
        this.transactions = newTransactions
        this.categoryMap = newCategoryMap
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecentViewHolder {
        val binding = ItemRecentTransactionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return RecentViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RecentViewHolder, position: Int) {
        holder.bind(transactions[position])
    }

    override fun getItemCount(): Int = transactions.size

    inner class RecentViewHolder(private val binding: ItemRecentTransactionBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(transaction: Transaction) {
            val context = binding.root.context
            binding.tvTitle.text = transaction.title

            val categoryName = categoryMap[transaction.categoryId] ?: "Kategori"
            val dateText = FormatUtils.formatDate(transaction.dateMillis)
            binding.tvSubtitle.text = "$categoryName • $dateText"

            val formattedAmount = FormatUtils.formatRupiah(transaction.amount)
            if (transaction.type == TransactionType.INCOME) {
                binding.ivTypeIcon.setImageResource(R.drawable.ic_income)
                binding.ivTypeIcon.setBackgroundResource(R.drawable.bg_icon_circle_income)
                binding.ivTypeIcon.setColorFilter(ContextCompat.getColor(context, R.color.neon_green))

                binding.tvAmount.text = "+ $formattedAmount"
                binding.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.neon_green))
            } else {
                binding.ivTypeIcon.setImageResource(R.drawable.ic_expense)
                binding.ivTypeIcon.setBackgroundResource(R.drawable.bg_icon_circle_expense)
                binding.ivTypeIcon.setColorFilter(ContextCompat.getColor(context, R.color.expense_red))

                binding.tvAmount.text = "- $formattedAmount"
                binding.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.expense_red))
            }
        }
    }
}
