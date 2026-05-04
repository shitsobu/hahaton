package com.yourapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourapp.data.model.Transaction
import com.yourapp.data.repository.TransactionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class CategoryExpense(
    val category: String,
    val amount: Double,
    val percentage: Float
)

data class MonthlyData(
    val month: String,
    val income: Double,
    val expense: Double
)

data class ReportUiState(
    val categoryExpenses: List<CategoryExpense> = emptyList(),
    val monthlyData: List<MonthlyData> = emptyList(),
    val isLoading: Boolean = true
)

class ReportViewModel(
    private val repository: TransactionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportUiState())
    val uiState: StateFlow<ReportUiState> = _uiState.asStateFlow()

    init {
        loadReportData()
    }

    private fun loadReportData() {
        viewModelScope.launch {
            repository.transactions.collect { transactions ->
                _uiState.value = ReportUiState(
                    categoryExpenses = calculateCategoryExpenses(transactions),
                    monthlyData = calculateMonthlyData(transactions),
                    isLoading = false
                )
            }
        }
    }

    private fun calculateCategoryExpenses(transactions: List<Transaction>): List<CategoryExpense> {
        val expenses = transactions.filter { it.type == "expense" }
        val totalExpense = expenses.sumOf { it.amount }

        return expenses
            .groupBy { it.category }
            .map { (category, categoryTransactions) ->
                val amount = categoryTransactions.sumOf { it.amount }
                CategoryExpense(
                    category = category,
                    amount = amount,
                    percentage = if (totalExpense > 0) ((amount / totalExpense) * 100).toFloat() else 0f
                )
            }
            .sortedByDescending { it.amount }
    }

    private fun calculateMonthlyData(transactions: List<Transaction>): List<MonthlyData> {
        val dateFormat = SimpleDateFormat("MMM yyyy", Locale.getDefault())

        return transactions
            .groupBy { dateFormat.format(Date(it.date)) }
            .map { (month, monthTransactions) ->
                MonthlyData(
                    month = month,
                    income = monthTransactions.filter { it.type == "income" }.sumOf { it.amount },
                    expense = monthTransactions.filter { it.type == "expense" }.sumOf { it.amount }
                )
            }
            .sortedBy { it.month }
    }

    fun exportToCsv(): String {
        val transactions = _uiState.value.categoryExpenses
        val sb = StringBuilder()
        sb.append("Категория,Сумма,Процент\n")
        transactions.forEach {
            sb.append("${it.category},${it.amount},${it.percentage}%\n")
        }
        return sb.toString()
    }
}