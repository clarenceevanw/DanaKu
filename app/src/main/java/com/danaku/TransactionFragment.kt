package com.danaku

import android.app.DatePickerDialog
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.danaku.databinding.DialogCustomAlertBinding
import com.danaku.databinding.DialogTransactionFormBinding
import com.danaku.databinding.FragmentTransactionBinding
import java.util.Calendar

class TransactionFragment : Fragment() {

    private var _binding: FragmentTransactionBinding? = null
    private val binding get() = _binding!!

    private lateinit var storage: FinanceStorage
    private lateinit var adapter: TransactionAdapter
    private lateinit var transactionType: TransactionType

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val typeName = arguments?.getString(ARG_TYPE) ?: TransactionType.INCOME.name
        transactionType = TransactionType.valueOf(typeName)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTransactionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        storage = FinanceStorage(requireContext())

        setupHeader()
        setupRecyclerView()
        setupListeners()
        loadData()
    }

    private fun setupHeader() {
        if (transactionType == TransactionType.INCOME) {
            binding.tvSummaryLabel.text = "Total ${getString(R.string.title_income)}"
            binding.tvTotalAmount.setTextColor(ContextCompat.getColor(requireContext(), R.color.neon_green))
        } else {
            binding.tvSummaryLabel.text = "Total ${getString(R.string.title_expense)}"
            binding.tvTotalAmount.setTextColor(ContextCompat.getColor(requireContext(), R.color.expense_red))
        }
    }

    private fun setupRecyclerView() {
        adapter = TransactionAdapter(
            transactions = emptyList(),
            categoryMap = emptyMap(),
            onEditClick = { transaction -> showFormDialog(transaction) },
            onDeleteClick = { transaction -> confirmDeleteTransaction(transaction) }
        )
        binding.rvTransactions.layoutManager = LinearLayoutManager(requireContext())
        binding.rvTransactions.adapter = adapter
    }

    private fun setupListeners() {
        binding.fabAddTransaction.setOnClickListener {
            showFormDialog(null)
        }
    }

    private fun loadData() {
        val transactions = storage.getTransactionsByType(transactionType)
        val categoryMap = storage.getCategories().associate { it.id to it.name }
        adapter.updateData(transactions, categoryMap)

        val total = storage.getTotalByType(transactionType)
        binding.tvTotalAmount.text = FormatUtils.formatRupiah(total)

        binding.tvEmptyState.visibility = if (transactions.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showFormDialog(transactionToEdit: Transaction?) {
        val categories = storage.getCategoriesByType(transactionType)
        if (categories.isEmpty()) {
            Toast.makeText(requireContext(), R.string.no_category_available, Toast.LENGTH_LONG).show()
            return
        }

        val dialogBinding = DialogTransactionFormBinding.inflate(layoutInflater)
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(dialogBinding.root)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.90).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )

        val isEdit = transactionToEdit != null
        val typeLabel = getString(
            if (transactionType == TransactionType.INCOME) R.string.title_income else R.string.title_expense
        )
        val actionLabel = getString(if (isEdit) R.string.action_edit else R.string.action_add)
        dialogBinding.tvDialogTitle.text = "$actionLabel $typeLabel"

        val categoryNames = categories.map { it.name }
        val spinnerAdapter = ArrayAdapter(requireContext(), R.layout.item_spinner_category, categoryNames)
        spinnerAdapter.setDropDownViewResource(R.layout.item_spinner_category)
        dialogBinding.spinnerCategory.adapter = spinnerAdapter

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
            val categoryIndex = categories.indexOfFirst { it.id == transactionToEdit.categoryId }
            if (categoryIndex != -1) {
                dialogBinding.spinnerCategory.setSelection(categoryIndex)
            }
        }

        dialogBinding.btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.btnSave.setOnClickListener {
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
            val selectedCategory = categories[dialogBinding.spinnerCategory.selectedItemPosition]

            if (isEdit) {
                storage.updateTransaction(
                    transactionToEdit.copy(
                        title = title,
                        amount = amount,
                        categoryId = selectedCategory.id,
                        dateMillis = selectedMillis
                    )
                )
            } else {
                storage.addTransaction(
                    Transaction(
                        title = title,
                        amount = amount,
                        type = transactionType,
                        categoryId = selectedCategory.id,
                        dateMillis = selectedMillis
                    )
                )
            }

            loadData()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun confirmDeleteTransaction(transaction: Transaction) {
        val alertBinding = DialogCustomAlertBinding.inflate(layoutInflater)
        val dialog = Dialog(requireContext())
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(alertBinding.root)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.90).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )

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
            loadData()
            dialog.dismiss()
        }

        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val ARG_TYPE = "arg_transaction_type"

        fun newInstance(type: TransactionType): TransactionFragment {
            val fragment = TransactionFragment()
            val bundle = Bundle().apply {
                putString(ARG_TYPE, type.name)
            }
            fragment.arguments = bundle
            return fragment
        }
    }
}
