package com.yourapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourapp.data.model.Transaction
import com.yourapp.data.repository.TransactionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DashboardUiState(
    val balance: Double = 0.0,
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val recentTransactions: List<Transaction> = emptyList(),
    val isLoading: Boolean = true
)

class DashboardViewModel(
    private val repository: TransactionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        loadDashboardData()
    }

    private fun loadDashboardData() {
        viewModelScope.launch {
            repository.transactions.collect { transactions ->
                val income = transactions.filter { it.type == "income" }.sumOf { it.amount }
                val expense = transactions.filter { it.type == "expense" }.sumOf { it.amount }
                val balance = income - expense
                val recent = transactions.take(5) // последние 5

                _uiState.value = DashboardUiState(
                    balance = balance,
                    totalIncome = income,
                    totalExpense = expense,
                    recentTransactions = recent,
                    isLoading = false
                )
            }
        }
    }
}