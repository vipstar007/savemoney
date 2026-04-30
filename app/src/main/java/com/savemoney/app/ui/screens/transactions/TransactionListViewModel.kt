package com.savemoney.app.ui.screens.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.savemoney.app.data.remote.dto.TransactionHistoryDto
import com.savemoney.app.data.repository.StockMateException
import com.savemoney.app.data.repository.StockMateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

// ─── UI State ─────────────────────────────────────────────────────────────────

sealed interface TransactionListUiState {
    data object Loading : TransactionListUiState
    data class Success(val transactions: List<TransactionHistoryDto>) : TransactionListUiState
    data class Error(val message: String) : TransactionListUiState
}

// ─── ViewModel ────────────────────────────────────────────────────────────────

@HiltViewModel
class TransactionListViewModel @Inject constructor(
    private val repository: StockMateRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<TransactionListUiState>(TransactionListUiState.Loading)
    val uiState: StateFlow<TransactionListUiState> = _uiState.asStateFlow()

    init {
        loadTransactions()
    }

    fun retry() = loadTransactions()

    private fun loadTransactions() {
        viewModelScope.launch {
            _uiState.value = TransactionListUiState.Loading
            repository.getTransactions()
                .onSuccess { list ->
                    _uiState.value = TransactionListUiState.Success(list)
                }
                .onFailure { cause ->
                    _uiState.value = TransactionListUiState.Error(cause.toMessage())
                }
        }
    }

    private fun Throwable.toMessage(): String = when (this) {
        is StockMateException.Unauthorized       -> "Session expired. Please log in again."
        is StockMateException.NetworkUnavailable -> "No internet connection."
        is StockMateException.ServerError        -> message ?: "Server error. Try again later."
        else                                     -> message ?: "Something went wrong."
    }
}
