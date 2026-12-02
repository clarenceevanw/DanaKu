package com.danaku

import android.app.DatePickerDialog
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.danaku.databinding.DialogCustomAlertBinding
import com.danaku.databinding.DialogTransactionFormBinding
import com.danaku.databinding.FragmentAllTransactionsBinding
import java.util.Calendar

class AllTransactionsFragment : Fragment() {

    private var _binding: FragmentAllTransactionsBinding? = null
    private val binding get() = _binding!!

    private lateinit var storage: FinanceStorage
    private lateinit var adapter: TransactionAdapter

    private var currentTypeFilter: TransactionType? = null
    private var currentCategoryIdFilter: String? = null
    private var currentSort: TransactionSort = TransactionSort.NEWEST
    private var filteredCategories: List<Category> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAllTransactionsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        storage = FinanceStorage(requireContext())

        setupRecyclerView()
        setupSearch()
        setupTypeFilter()
        setupCategoryFilter()
        setupSortSpinner()
        setupFab()
        loadTransactions()
    }

    private fun setupRecyclerView() {
        adapter = TransactionAdapter(
            transactions = emptyList(),
            categoryMap = emptyMap(),
            onEditClick = { transaction -> showFormDialog(transaction) },
            onDeleteClick = { transaction -> confirmDeleteTransaction(transaction) }
        )
        binding.rvAllTransactions.layoutManager = LinearLayoutManager(requireContext())
        binding.rvAllTransactions.adapter = adapter
    }

    private fun setupFab() {
        binding.fabAddTransaction.setOnClickListener {
            showFormDialog(null)
        }
    }

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                loadTransactions()
            }
        })
    }

    private fun setupTypeFilter() {
        val typeOptions = listOf(
            getString(R.string.filter_all_types),
            getString(R.string.title_income),
            getString(R.string.title_expense)
        )
        val spinnerAdapter = ArrayAdapter(requireContext(), R.layout.item_spinner_category, typeOptions)
        spinnerAdapter.setDropDownViewResource(R.layout.item_spinner_category)
        binding.spinnerTypeFilter.adapter = spinnerAdapter

        binding.spinnerTypeFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                currentTypeFilter = when (position) {
                    1 -> TransactionType.INCOME
                    2 -> TransactionType.EXPENSE
                    else -> null
                }
                currentCategoryIdFilter = null
                setupCategoryFilter()
                loadTransactions()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
    }

    private fun setupCategoryFilter() {
        filteredCategories = if (currentTypeFilter == null) {
            storage.getCategories()
        } else {
            storage.getCategoriesByType(currentTypeFilter!!)
        }

        val categoryLabels = mutableListOf(getString(R.string.filter_all_categories))
        categoryLabels.addAll(filteredCategories.map { it.name })

        val spinnerAdapter = ArrayAdapter(requireContext(), R.layout.item_spinner_category, categoryLabels)
        spinnerAdapter.setDropDownViewResource(R.layout.item_spinner_category)
        binding.spinnerCategoryFilter.adapter = spinnerAdapter

        binding.spinnerCategoryFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                currentCategoryIdFilter = if (position == 0) {
                    null
                } else {
                    filteredCategories[position - 1].id
                }
                loadTransactions()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
    }

    private fun setupSortSpinner() {
        val sortOptions = listOf(
            getString(R.string.sort_newest),
            getString(R.string.sort_oldest),
            getString(R.string.sort_highest),
            getString(R.string.sort_lowest)
        )
        val spinnerAdapter = ArrayAdapter(requireContext(), R.layout.item_spinner_category, sortOptions)
        spinnerAdapter.setDropDownViewResource(R.layout.item_spinner_category)
        binding.spinnerSort.adapter = spinnerAdapter

        binding.spinnerSort.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                currentSort = when (position) {
                    1 -> TransactionSort.OLDEST
                    2 -> TransactionSort.HIGHEST_AMOUNT
                    3 -> TransactionSort.LOWEST_AMOUNT
                    else -> TransactionSort.NEWEST
                }
                loadTransactions()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
    }

    private fun loadTransactions() {
        val query = binding.etSearch.text?.toString().orEmpty()
        val result = storage.getFilteredTransactions(
            query = query,
            typeFilter = currentTypeFilter,
            categoryIdFilter = currentCategoryIdFilter,
            sortOption = currentSort
        )
        val categoryMap = storage.getCategories().associate { it.id to it.name }
        adapter.updateData(result, categoryMap)

        binding.tvEmptyState.visibility = if (result.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showFormDialog(transactionToEdit: Transaction?) {
        if (storage.getCategories().isEmpty()) {
            Toast.makeText(requireContext(), R.string.no_category_available, Toast.LENGTH_LONG).show()
            return
        }

        val dialogBinding = DialogTransactionFormBinding.inflate(layoutInflater)
        val dialog = createRoundedDialog(dialogBinding.root)

        val isEdit = transactionToEdit != null
        dialogBinding.tvDialogTitle.text = getString(
            if (isEdit) R.string.action_edit else R.string.action_add
        )

        var selectedType = transactionToEdit?.type ?: (currentTypeFilter ?: TransactionType.EXPENSE)
        var currentCategories: List<Category> = emptyList()

        fun refreshCategorySpinner(type: TransactionType, preselectCategoryId: String? = null) {
            currentCategories = storage.getCategoriesByType(type)
            val categoryNames = if (currentCategories.isEmpty()) {
                listOf("Belum ada kategori")
            } else {
                currentCategories.map { it.name }
            }
            val spinnerAdapter = ArrayAdapter(requireContext(), R.layout.item_spinner_category, categoryNames)
            spinnerAdapter.setDropDownViewResource(R.layout.item_spinner_category)
            dialogBinding.spinnerCategory.adapter = spinnerAdapter

            if (preselectCategoryId != null) {
                val index = currentCategories.indexOfFirst { it.id == preselectCategoryId }
                if (index != -1) {
                    dialogBinding.spinnerCategory.setSelection(index)
                }
            }
        }

        if (selectedType == TransactionType.INCOME) {
            dialogBinding.rbIncome.isChecked = true
        } else {
            dialogBinding.rbExpense.isChecked = true
        }
        refreshCategorySpinner(selectedType, transactionToEdit?.categoryId)

        dialogBinding.rgTransactionType.setOnCheckedChangeListener { _, checkedId ->
            selectedType = if (checkedId == R.id.rbIncome) {
                TransactionType.INCOME
            } else {
                TransactionType.EXPENSE
            }
            dialogBinding.tvErrorMessage.visibility = View.GONE
            refreshCategorySpinner(selectedType)
        }

        val calendar = Calendar.getInstance()
        var selectedMillis = transactionToEdit?.dateMillis ?: calendar.timeInMillis
        calendar.timeInMillis = selectedMillis
        dialogBinding.tvSelectedDate.text = FormatUtils.formatDate(selectedMillis)

        dialogBinding.tvSelectedDate.setOnClickListener {
            DatePickerDialog(
                requireContext(),
                { _, year, month, dayOfMonth ->
                    calendar.set(year, month, dayOfMonth)
                    selectedMillis = calendar.timeInMillis
                    dialogBinding.tvSelectedDate.text = FormatUtils.formatDate(selectedMillis)
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        if (isEdit) {
            dialogBinding.etTitle.setText(transactionToEdit.title)
            dialogBinding.etAmount.setText(transactionToEdit.amount.toString())
        }

        dialogBinding.btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.btnSave.setOnClickListener {
            if (currentCategories.isEmpty()) {
                dialogBinding.tvErrorMessage.text = getString(R.string.no_category_available)
                dialogBinding.tvErrorMessage.visibility = View.VISIBLE
                return@setOnClickListener
            }

            val title = dialogBinding.etTitle.text.toString().trim()
            if (title.isEmpty()) {
                dialogBinding.tvErrorMessage.text = getString(R.string.field_required)
                dialogBinding.tvErrorMessage.visibility = View.VISIBLE
                return@setOnClickListener
            }

            val amount = dialogBinding.etAmount.text.toString().trim().toLongOrNull() ?: 0L
            if (amount <= 0L) {
                dialogBinding.tvErrorMessage.text = getString(R.string.amount_greater_than_zero)
                dialogBinding.tvErrorMessage.visibility = View.VISIBLE
                return@setOnClickListener
            }

            dialogBinding.tvErrorMessage.visibility = View.GONE
            val selectedCategory = currentCategories[dialogBinding.spinnerCategory.selectedItemPosition]

            if (isEdit) {
                storage.updateTransaction(
                    transactionToEdit.copy(
                        title = title,
                        amount = amount,
                        type = selectedType,
                        categoryId = selectedCategory.id,
                        dateMillis = selectedMillis
                    )
                )
            } else {
                storage.addTransaction(
                    Transaction(
                        title = title,
                        amount = amount,
                        type = selectedType,
                        categoryId = selectedCategory.id,
                        dateMillis = selectedMillis
                    )
                )
            }

            loadTransactions()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun confirmDeleteTransaction(transaction: Transaction) {
        val alertBinding = DialogCustomAlertBinding.inflate(layoutInflater)
        val dialog = createRoundedDialog(alertBinding.root)

        alertBinding.tvAlertTitle.text = getString(R.string.delete_confirm_title)
        alertBinding.tvAlertMessage.text = getString(R.string.delete_transaction_message)
        alertBinding.btnAlertNegative.visibility = View.VISIBLE
        alertBinding.btnAlertNegative.setOnClickListener {
            dialog.dismiss()
        }

        alertBinding.btnAlertPositive.text = getString(R.string.action_delete)
        alertBinding.btnAlertPositive.backgroundTintList =
            ContextCompat.getColorStateList(requireContext(), R.color.expense_red)
        alertBinding.btnAlertPositive.setTextColor(ContextCompat.getColor(requireContext(), R.color.white))

        alertBinding.btnAlertPositive.setOnClickListener {
            storage.deleteTransaction(transaction.id)
            loadTransactions()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun createRoundedDialog(rootView: View): Dialog {
        return Dialog(requireContext()).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            setContentView(rootView)
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            window?.setLayout(
                (resources.displayMetrics.widthPixels * 0.90).toInt(),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
