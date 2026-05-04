package com.yourapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourapp.data.model.Budget
import com.yourapp.data.repository.BudgetRepository
import com.yourapp.data.repository.TransactionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BudgetWithSpent(
    val budget: Budget,
    val spent: Double,
    val isExceeded: Boolean
)

data class BudgetUiState(
    val budgetsWithSpent: List<BudgetWithSpent> = emptyList(),
    val isLoading: Boolean = true
)

class BudgetViewModel(
    private val budgetRepository: BudgetRepository,
    private val transactionRepository: TransactionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(BudgetUiState())
    val uiState: StateFlow<BudgetUiState> = _uiState.asStateFlow()

    init {
        loadBudgets()
    }

    private fun loadBudgets() {
        viewModelScope.launch {
            budgetRepository.budgets.collect { budgets ->
                transactionRepository.transactions.collect { transactions ->
                    val budgetsWithSpent = budgets.map { budget ->
                        val spent = transactions
                            .filter { it.category == budget.category && it.type == "expense" }
                            .sumOf { it.amount }

                        BudgetWithSpent(
                            budget = budget,
                            spent = spent,
                            isExceeded = spent > budget.limit
                        )
                    }

                    _uiState.value = BudgetUiState(
                        budgetsWithSpent = budgetsWithSpent,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun addBudget(category: String, limit: Double) {
        viewModelScope.launch {
            val budget = Budget(category = category, limit = limit)
            budgetRepository.insert(budget)
        }
    }

    fun deleteBudget(budget: Budget) {
        viewModelScope.launch {
            budgetRepository.delete(budget)
        }
    }

    fun getExceededBudgets(): List<BudgetWithSpent> {
        return _uiState.value.budgetsWithSpent.filter { it.isExceeded }
    }
}