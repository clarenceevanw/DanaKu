package com.danaku

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.danaku.databinding.FragmentHomeBinding

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var storage: FinanceStorage
    private lateinit var recentAdapter: RecentTransactionAdapter
    private var isBalanceVisible = true

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        storage = FinanceStorage(requireContext())

        setupRecyclerView()
        setupListeners()
        loadDashboardData()
    }

    override fun onResume() {
        super.onResume()
        loadDashboardData()
    }

    private fun setupRecyclerView() {
        recentAdapter = RecentTransactionAdapter(emptyList(), emptyMap())
        binding.rvRecentTransactions.layoutManager = LinearLayoutManager(requireContext())
        binding.rvRecentTransactions.adapter = recentAdapter
    }

    private fun setupListeners() {
        binding.btnToggleBalance.setOnClickListener {
            isBalanceVisible = !isBalanceVisible
            updateBalanceDisplay()
        }

        binding.tvViewAll.setOnClickListener {
            (activity as? MainActivity)?.selectTab(R.id.nav_transactions)
        }
    }

    private fun loadDashboardData() {
        updateBalanceDisplay()

        val totalIncome = storage.getTotalByType(TransactionType.INCOME)
        val totalExpense = storage.getTotalByType(TransactionType.EXPENSE)
        binding.tvTotalIncome.text = "+ ${FormatUtils.formatRupiah(totalIncome)}"
        binding.tvTotalExpense.text = "- ${FormatUtils.formatRupiah(totalExpense)}"

        val recent = storage.getRecentTransactions(5)
        val categoryMap = storage.getCategories().associate { it.id to it.name }
        recentAdapter.updateData(recent, categoryMap)

        binding.tvEmptyRecent.visibility = if (recent.isEmpty()) View.VISIBLE else View.GONE
        binding.rvRecentTransactions.visibility = if (recent.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun updateBalanceDisplay() {
        val balance = storage.getBalance()
        if (isBalanceVisible) {
            val formatted = if (balance < 0) {
                "- ${FormatUtils.formatRupiah(kotlin.math.abs(balance))}"
            } else {
                FormatUtils.formatRupiah(balance)
            }
            binding.tvTotalBalance.text = formatted
            binding.btnToggleBalance.setImageResource(R.drawable.ic_visibility)
        } else {
            binding.tvTotalBalance.text = "Rp ••••••••"
            binding.btnToggleBalance.setImageResource(R.drawable.ic_visibility_off)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
