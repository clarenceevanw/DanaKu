package com.danaku

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.danaku.databinding.ItemCategoryReportBinding

class CategoryReportAdapter(
    private var items: List<CategorySummary>,
    private var reportType: TransactionType = TransactionType.EXPENSE
) : RecyclerView.Adapter<CategoryReportAdapter.ReportViewHolder>() {

    fun updateData(newItems: List<CategorySummary>, type: TransactionType) {
        this.items = newItems
        this.reportType = type
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReportViewHolder {
        val binding = ItemCategoryReportBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ReportViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ReportViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class ReportViewHolder(private val binding: ItemCategoryReportBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: CategorySummary) {
            val context = binding.root.context
            binding.tvCategoryName.text = item.categoryName
            binding.tvPercentage.text = "${item.percentage}% dari total"

            val formattedAmount = FormatUtils.formatRupiah(item.totalAmount)
            if (reportType == TransactionType.INCOME) {
                binding.ivCategoryIcon.setImageResource(R.drawable.ic_income)
                binding.ivCategoryIcon.setBackgroundResource(R.drawable.bg_icon_circle_income)
                binding.ivCategoryIcon.setColorFilter(ContextCompat.getColor(context, R.color.neon_green))
                binding.tvAmount.text = "+ $formattedAmount"
                binding.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.neon_green))
            } else {
                binding.ivCategoryIcon.setImageResource(R.drawable.ic_expense)
                binding.ivCategoryIcon.setBackgroundResource(R.drawable.bg_icon_circle_expense)
                binding.ivCategoryIcon.setColorFilter(ContextCompat.getColor(context, R.color.expense_red))
                binding.tvAmount.text = "- $formattedAmount"
                binding.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.expense_red))
            }
        }
    }
}
