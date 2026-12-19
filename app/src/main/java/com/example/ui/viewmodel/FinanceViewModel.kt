package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Bill
import com.example.data.repository.FinanceRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class FinanceViewModel(
    private val repository: FinanceRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private var salarySaveJob: Job? = null

    val billsState: StateFlow<UiState<List<Bill>>> = repository.observeBills(currentUserId)
        .map<List<Bill>, UiState<List<Bill>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing bills", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to sync allocations from cloud."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val salaryState: StateFlow<UiState<Double>> = repository.observeBudgetConfig(currentUserId)
        .map<com.example.data.model.BudgetConfig?, UiState<Double>> { config ->
            UiState.Success(config?.salary ?: 0.0)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing budget config", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to sync monthly income."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val bills: StateFlow<List<Bill>> = billsState
        .map { state -> (state as? UiState.Success)?.data ?: emptyList() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val salary: StateFlow<Double> = salaryState
        .map { state -> (state as? UiState.Success)?.data ?: 0.0 }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0.0
        )

    fun clearError() {
        _errorMessage.value = null
    }

    fun updateSalaryDebounced(newSalary: Double) {
        salarySaveJob?.cancel()
        salarySaveJob = viewModelScope.launch {
            delay(SALARY_DEBOUNCE_MILLIS)
            persistSalary(newSalary)
        }
    }

    fun saveSalaryImmediately(newSalary: Double) {
        salarySaveJob?.cancel()
        viewModelScope.launch {
            persistSalary(newSalary)
        }
    }

    private suspend fun persistSalary(newSalary: Double) {
        _isSyncing.value = true
        try {
            repository.updateSalary(currentUserId, newSalary)
                .onFailure { error ->
                    _errorMessage.value = error.localizedMessage ?: "Failed to save monthly income."
                }
        } finally {
            _isSyncing.value = false
        }
    }

    fun addBill(
        name: String,
        amount: Double,
        isSavings: Boolean = false,
        isLoan: Boolean = false,
        isSubscription: Boolean = false,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                val currentBills = bills.value
                val nextIndex = if (currentBills.isEmpty()) 0 else currentBills.maxOf { it.orderIndex } + 1
                repository.addBill(
                    userId = currentUserId,
                    name = name,
                    amount = amount,
                    orderIndex = nextIndex,
                    isSavings = isSavings,
                    isLoan = isLoan,
                    isSubscription = isSubscription
                ).onSuccess {
                    onSuccess()
                }.onFailure { error ->
                    _errorMessage.value = error.localizedMessage ?: "Failed to add allocation."
                }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun updateBill(bill: Bill, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                repository.updateBill(currentUserId, bill)
                    .onSuccess {
                        onSuccess()
                    }
                    .onFailure { error ->
                        _errorMessage.value = error.localizedMessage ?: "Failed to update allocation."
                    }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun deleteBill(bill: Bill) {
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                repository.deleteBill(currentUserId, bill.id)
                    .onFailure { error ->
                        _errorMessage.value = error.localizedMessage ?: "Failed to delete allocation."
                    }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun reorderBills(list: List<Bill>, fromIndex: Int, toIndex: Int) {
        val mutableList = list.toMutableList()
        if (fromIndex in mutableList.indices && toIndex in mutableList.indices) {
            val item = mutableList.removeAt(fromIndex)
            mutableList.add(toIndex, item)
            viewModelScope.launch {
                _isSyncing.value = true
                try {
                    repository.reorderBills(currentUserId, mutableList)
                        .onFailure { error ->
                            _errorMessage.value = error.localizedMessage ?: "Failed to reorder allocations."
                        }
                } finally {
                    _isSyncing.value = false
                }
            }
        }
    }

    companion object {
        private const val TAG = "FinanceViewModel"
        private const val STOP_TIMEOUT_MILLIS = 5000L
        private const val SALARY_DEBOUNCE_MILLIS = 600L
    }
}
