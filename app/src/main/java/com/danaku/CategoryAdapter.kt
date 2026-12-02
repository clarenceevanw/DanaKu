package com.danaku

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.danaku.databinding.ItemCategoryBinding

class CategoryAdapter(
    private var categories: List<Category>,
    private val onEditClick: (Category) -> Unit,
    private val onDeleteClick: (Category) -> Unit
) : RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder>() {

    fun updateData(newCategories: List<Category>) {
        this.categories = newCategories
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val binding = ItemCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CategoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        holder.bind(categories[position])
    }

    override fun getItemCount(): Int = categories.size

    inner class CategoryViewHolder(private val binding: ItemCategoryBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(category: Category) {
            val context = binding.root.context
            binding.tvCategoryName.text = category.name

            if (category.type == TransactionType.INCOME) {
                binding.ivCategoryIcon.setImageResource(R.drawable.ic_income)
                binding.ivCategoryIcon.setBackgroundResource(R.drawable.bg_icon_circle_income)
                binding.ivCategoryIcon.setColorFilter(ContextCompat.getColor(context, R.color.neon_green))
            } else {
                binding.ivCategoryIcon.setImageResource(R.drawable.ic_expense)
                binding.ivCategoryIcon.setBackgroundResource(R.drawable.bg_icon_circle_expense)
                binding.ivCategoryIcon.setColorFilter(ContextCompat.getColor(context, R.color.expense_red))
            }

            binding.btnEdit.setOnClickListener { onEditClick(category) }
            binding.btnDelete.setOnClickListener { onDeleteClick(category) }
        }
    }
}
