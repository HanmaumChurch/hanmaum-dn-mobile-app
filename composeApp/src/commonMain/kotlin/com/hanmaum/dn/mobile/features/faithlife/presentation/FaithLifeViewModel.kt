package com.hanmaum.dn.mobile.features.faithlife.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hanmaum.dn.mobile.features.faithlife.domain.model.FaithLife
import com.hanmaum.dn.mobile.features.faithlife.domain.model.Growth
import com.hanmaum.dn.mobile.features.faithlife.domain.repository.FaithLifeRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FaithLifeState(val life: FaithLife? = null, val loading: Boolean = true, val failed: Boolean = false) {
    val stage = life?.stage ?: Growth.SEED
    val showRetry = !loading && (failed || life?.partialFailure == true)
}

class FaithLifeViewModel(private val repository: FaithLifeRepository) : ViewModel() {
    private val state = MutableStateFlow(FaithLifeState())
    val uiState = state.asStateFlow()
    private var request: Job? = null

    fun refresh() {
        if (request?.isActive == true) return
        request = viewModelScope.launch {
            state.value = state.value.copy(loading = true, failed = false)
            state.value = repository.load().fold(
                onSuccess = { FaithLifeState(life = it, loading = false) },
                onFailure = { state.value.copy(loading = false, failed = true) },
            )
        }
    }
}
