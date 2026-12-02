package com.danaku

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.danaku.databinding.FragmentReportBinding
import java.util.Calendar
import kotlin.math.abs

class ReportFragment : Fragment() {

    private var _binding: FragmentReportBinding? = null
    private val binding get() = _binding!!

    private lateinit var storage: FinanceStorage
    private lateinit var reportAdapter: CategoryReportAdapter

    private val currentCalendar = Calendar.getInstance()
    private var selectedType = TransactionType.EXPENSE

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentReportBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        storage = FinanceStorage(requireContext())

        setupRecyclerView()
        setupListeners()
        updateTypeToggleStyle()
        loadReportData()
    }

    private fun setupRecyclerView() {
        reportAdapter = CategoryReportAdapter(emptyList(), selectedType)
        binding.rvCategoryBreakdown.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCategoryBreakdown.adapter = reportAdapter
    }

    private fun setupListeners() {
        binding.btnPrevMonth.setOnClickListener {
            currentCalendar.add(Calendar.MONTH, -1)
            loadReportData()
        }

        binding.btnNextMonth.setOnClickListener {
            currentCalendar.add(Calendar.MONTH, 1)
            loadReportData()
        }

        binding.tabExpense.setOnClickListener {
            if (selectedType != TransactionType.EXPENSE) {
                selectedType = TransactionType.EXPENSE
                updateTypeToggleStyle()
                loadReportData()
            }
        }

        binding.tabIncome.setOnClickListener {
            if (selectedType != TransactionType.INCOME) {
                selectedType = TransactionType.INCOME
                updateTypeToggleStyle()
                loadReportData()
            }
        }
    }

    private fun updateTypeToggleStyle() {
        val context = requireContext()
        if (selectedType == TransactionType.EXPENSE) {
            binding.tabExpense.setBackgroundResource(R.drawable.bg_icon_circle_expense)
            binding.tabExpense.setTextColor(ContextCompat.getColor(context, R.color.expense_red))

            binding.tabIncome.setBackgroundColor(Color.TRANSPARENT)
            binding.tabIncome.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
        } else {
            binding.tabIncome.setBackgroundResource(R.drawable.bg_icon_circle_income)
            binding.tabIncome.setTextColor(ContextCompat.getColor(context, R.color.neon_green))

            binding.tabExpense.setBackgroundColor(Color.TRANSPARENT)
            binding.tabExpense.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
        }
    }

    private fun loadReportData() {
        val year = currentCalendar.get(Calendar.YEAR)
        val month = currentCalendar.get(Calendar.MONTH)

        binding.tvSelectedMonth.text = FormatUtils.formatMonthYear(year, month)

        val income = storage.getMonthlyTotal(year, month, TransactionType.INCOME)
        val expense = storage.getMonthlyTotal(year, month, TransactionType.EXPENSE)
        val net = income - expense

        binding.tvMonthlyIncome.text = "+ ${FormatUtils.formatRupiah(income)}"
        binding.tvMonthlyExpense.text = "- ${FormatUtils.formatRupiah(expense)}"

        binding.tvMonthlyNet.text = if (net >= 0) {
            "+ ${FormatUtils.formatRupiah(net)}"
        } else {
            "- ${FormatUtils.formatRupiah(abs(net))}"
        }

        val breakdown = storage.getCategoryBreakdownForMonth(year, month, selectedType)
        reportAdapter.updateData(breakdown, selectedType)

        binding.tvEmptyReport.visibility = if (breakdown.isEmpty()) View.VISIBLE else View.GONE
        binding.rvCategoryBreakdown.visibility = if (breakdown.isEmpty()) View.GONE else View.VISIBLE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
