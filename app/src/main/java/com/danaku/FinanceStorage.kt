package com.danaku

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.Calendar

class FinanceStorage(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    companion object {
        private const val PREF_NAME = "danaku_prefs"
        private const val CATEGORIES_NAME = "categories_json"
        private const val TRANSACTIONS_NAME = "transactions_json"

        fun categoriesToJson(categories: List<Category>, gson: Gson = Gson()): String {
            return gson.toJson(categories)
        }

        fun categoriesFromJson(json: String?, gson: Gson = Gson()): List<Category> {
            if (json.isNullOrBlank()) return emptyList()
            val type = object : TypeToken<List<Category>>() {}.type
            return gson.fromJson(json, type) ?: emptyList()
        }

        fun transactionsToJson(transactions: List<Transaction>, gson: Gson = Gson()): String {
            return gson.toJson(transactions)
        }

        fun transactionsFromJson(json: String?, gson: Gson = Gson()): List<Transaction> {
            if (json.isNullOrBlank()) return emptyList()
            val type = object : TypeToken<List<Transaction>>() {}.type
            return gson.fromJson(json, type) ?: emptyList()
        }

        fun calculateBalance(transactions: List<Transaction>): Long {
            val totalIncome = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
            val totalExpense = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
            return totalIncome - totalExpense
        }

        fun filterAndSortTransactions(
            transactions: List<Transaction>,
            categoryMap: Map<String, String>,
            query: String = "",
            typeFilter: TransactionType? = null,
            categoryIdFilter: String? = null,
            sortOption: TransactionSort = TransactionSort.NEWEST
        ): List<Transaction> {
            val trimmedQuery = query.trim().lowercase()

            val filtered = transactions.filter { tx ->
                val matchesType = typeFilter == null || tx.type == typeFilter
                val matchesCategory = categoryIdFilter.isNullOrBlank() || tx.categoryId == categoryIdFilter
                val categoryName = categoryMap[tx.categoryId].orEmpty().lowercase()
                val matchesQuery = trimmedQuery.isEmpty() ||
                    tx.title.lowercase().contains(trimmedQuery) ||
                    categoryName.contains(trimmedQuery)
                matchesType && matchesCategory && matchesQuery
            }

            return when (sortOption) {
                TransactionSort.NEWEST -> filtered.sortedByDescending { it.dateMillis }
                TransactionSort.OLDEST -> filtered.sortedBy { it.dateMillis }
                TransactionSort.HIGHEST_AMOUNT -> filtered.sortedByDescending { it.amount }
                TransactionSort.LOWEST_AMOUNT -> filtered.sortedBy { it.amount }
            }
        }

        fun filterTransactionsByMonth(
            transactions: List<Transaction>,
            year: Int,
            month: Int
        ): List<Transaction> {
            val cal = Calendar.getInstance()
            return transactions.filter { tx ->
                cal.timeInMillis = tx.dateMillis
                cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == month
            }
        }

        fun calculateDailyTotals(
            transactions: List<Transaction>,
            year: Int,
            month: Int,
            type: TransactionType
        ): List<Pair<Int, Long>> {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, 1)
            }
            val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val dailyMap = mutableMapOf<Int, Long>()

            filterTransactionsByMonth(transactions, year, month)
                .filter { it.type == type }
                .forEach { tx ->
                    cal.timeInMillis = tx.dateMillis
                    val day = cal.get(Calendar.DAY_OF_MONTH)
                    dailyMap[day] = (dailyMap[day] ?: 0L) + tx.amount
                }

            return (1..daysInMonth).map { day -> day to (dailyMap[day] ?: 0L) }
        }

        fun calculateCategoryBreakdown(
            transactions: List<Transaction>,
            categoryMap: Map<String, String>,
            year: Int,
            month: Int,
            type: TransactionType
        ): List<CategorySummary> {
            val monthTransactions = filterTransactionsByMonth(transactions, year, month)
                .filter { it.type == type }
            val grandTotal = monthTransactions.sumOf { it.amount }
            if (grandTotal <= 0L) return emptyList()

            return monthTransactions
                .groupBy { it.categoryId }
                .map { (categoryId, items) ->
                    val sum = items.sumOf { it.amount }
                    val percentage = ((sum * 100.0) / grandTotal).toInt().coerceIn(0, 100)
                    CategorySummary(
                        categoryName = categoryMap[categoryId] ?: "Kategori",
                        totalAmount = sum,
                        percentage = percentage
                    )
                }
                .sortedByDescending { it.totalAmount }
        }
    }

    fun getCategories(): List<Category> {
        val json = prefs.getString(CATEGORIES_NAME, null)
        return categoriesFromJson(json, gson)
    }

    fun getCategoriesByType(type: TransactionType): List<Category> {
        return getCategories().filter { it.type == type }
    }

    fun findCategoryById(categoryId: String): Category? {
        return getCategories().find { it.id == categoryId }
    }

    fun addCategory(name: String, type: TransactionType): Boolean {
        val trimmed = name.trim()
        val current = getCategories().toMutableList()
        val exists = current.any { it.type == type && it.name.equals(trimmed, ignoreCase = true) }
        if (exists) return false

        current.add(Category(name = trimmed, type = type))
        saveCategories(current)
        return true
    }

    fun updateCategory(updated: Category): Boolean {
        val trimmed = updated.name.trim()
        val current = getCategories().toMutableList()
        val exists = current.any {
            it.id != updated.id && it.type == updated.type && it.name.equals(trimmed, ignoreCase = true)
        }
        if (exists) return false

        val index = current.indexOfFirst { it.id == updated.id }
        if (index != -1) {
            current[index] = updated.copy(name = trimmed)
            saveCategories(current)
            return true
        }
        return false
    }

    fun isCategoryUsed(categoryId: String): Boolean {
        return getTransactions().any { it.categoryId == categoryId }
    }

    fun deleteCategory(categoryId: String): Boolean {
        if (isCategoryUsed(categoryId)) {
            return false
        }
        val current = getCategories().toMutableList()
        val removed = current.removeAll { it.id == categoryId }
        if (removed) {
            saveCategories(current)
        }
        return removed
    }

    private fun saveCategories(categories: List<Category>) {
        val json = categoriesToJson(categories, gson)
        prefs.edit().putString(CATEGORIES_NAME, json).apply()
    }

    fun getTransactions(): List<Transaction> {
        val json = prefs.getString(TRANSACTIONS_NAME, null)
        return transactionsFromJson(json, gson)
    }

    fun getTransactionsByType(type: TransactionType): List<Transaction> {
        return getTransactions()
            .filter { it.type == type }
            .sortedByDescending { it.dateMillis }
    }

    fun addTransaction(transaction: Transaction) {
        val current = getTransactions().toMutableList()
        current.add(transaction)
        saveTransactions(current)
    }

    fun updateTransaction(updated: Transaction): Boolean {
        val current = getTransactions().toMutableList()
        val index = current.indexOfFirst { it.id == updated.id }
        if (index != -1) {
            current[index] = updated
            saveTransactions(current)
            return true
        }
        return false
    }

    fun deleteTransaction(transactionId: String): Boolean {
        val current = getTransactions().toMutableList()
        val removed = current.removeAll { it.id == transactionId }
        if (removed) {
            saveTransactions(current)
        }
        return removed
    }

    fun getTotalByType(type: TransactionType): Long {
        return getTransactionsByType(type).sumOf { it.amount }
    }

    fun getBalance(): Long {
        return calculateBalance(getTransactions())
    }

    fun getRecentTransactions(limit: Int = 5): List<Transaction> {
        return getTransactions()
            .sortedByDescending { it.dateMillis }
            .take(limit)
    }

    fun getFilteredTransactions(
        query: String = "",
        typeFilter: TransactionType? = null,
        categoryIdFilter: String? = null,
        sortOption: TransactionSort = TransactionSort.NEWEST
    ): List<Transaction> {
        val categoryMap = getCategories().associate { it.id to it.name }
        return filterAndSortTransactions(
            transactions = getTransactions(),
            categoryMap = categoryMap,
            query = query,
            typeFilter = typeFilter,
            categoryIdFilter = categoryIdFilter,
            sortOption = sortOption
        )
    }

    fun getTransactionsByMonth(year: Int, month: Int): List<Transaction> {
        return filterTransactionsByMonth(getTransactions(), year, month)
    }

    fun getMonthlyTotal(year: Int, month: Int, type: TransactionType): Long {
        return getTransactionsByMonth(year, month)
            .filter { it.type == type }
            .sumOf { it.amount }
    }

    fun getDailyTotalsForMonth(year: Int, month: Int, type: TransactionType): List<Pair<Int, Long>> {
        return calculateDailyTotals(getTransactions(), year, month, type)
    }

    fun getCategoryBreakdownForMonth(
        year: Int,
        month: Int,
        type: TransactionType
    ): List<CategorySummary> {
        val categoryMap = getCategories().associate { it.id to it.name }
        return calculateCategoryBreakdown(getTransactions(), categoryMap, year, month, type)
    }

    private fun saveTransactions(transactions: List<Transaction>) {
        val json = transactionsToJson(transactions, gson)
        prefs.edit().putString(TRANSACTIONS_NAME, json).apply()
    }
}
