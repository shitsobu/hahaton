package com.yourapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourapp.data.model.Transaction
import com.yourapp.data.repository.TransactionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TransactionUiState(
    val transactions: List<Transaction> = emptyList(),
    val filteredTransactions: List<Transaction> = emptyList(),
    val selectedCategory: String? = null,
    val selectedType: String? = null, // "income", "expense", или null = все
    val isLoading: Boolean = true
)

class TransactionViewModel(
    private val repository: TransactionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TransactionUiState())
    val uiState: StateFlow<TransactionUiState> = _uiState.asStateFlow()

    init {
        loadTransactions()
    }

    private fun loadTransactions() {
        viewModelScope.launch {
            repository.transactions.collect { transactions ->
                _uiState.value = _uiState.value.copy(
                    transactions = transactions,
                    filteredTransactions = applyFilters(transactions),
                    isLoading = false
                )
            }
        }
    }

    fun addTransaction(
        amount: Double,
        category: String,
        type: String,
        date: Long,
        note: String
    ) {
        viewModelScope.launch {
            val transaction = Transaction(
                amount = amount,
                category = category,
                type = type,
                date = date,
                note = note
            )
            repository.insert(transaction)
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.delete(transaction)
        }
    }

    fun filterByCategory(category: String?) {
        _uiState.value = _uiState.value.copy(
            selectedCategory = category,
            filteredTransactions = applyFilters(_uiState.value.transactions)
        )
    }

    fun filterByType(type: String?) {
        _uiState.value = _uiState.value.copy(
            selectedType = type,
            filteredTransactions = applyFilters(_uiState.value.transactions)
        )
    }

    private fun applyFilters(transactions: List<Transaction>): List<Transaction> {
        var result = transactions

        _uiState.value.selectedCategory?.let { category ->
            result = result.filter { it.category == category }
        }

        _uiState.value.selectedType?.let { type ->
            result = result.filter { it.type == type }
        }

        return result
    }
}