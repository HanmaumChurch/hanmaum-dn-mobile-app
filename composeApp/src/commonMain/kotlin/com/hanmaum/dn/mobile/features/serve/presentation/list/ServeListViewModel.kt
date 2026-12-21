package com.hanmaum.dn.mobile.features.serve.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hanmaum.dn.mobile.features.member.domain.repository.MemberRepository
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeOpportunity
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeResult
import com.hanmaum.dn.mobile.features.serve.domain.repository.ServeRepository
import com.hanmaum.dn.mobile.features.serve.presentation.isPending
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ServeListUiState(
    /** True only while there is nothing to show yet; a refresh keeps the rows on screen. */
    val isLoading: Boolean = true,
    /** In the server's order, next start first. Never re-sorted here. */
    val opportunities: List<ServeOpportunity> = emptyList(),
    val hasError: Boolean = false,
    /** 403: the account may not see 단기 사역 (any more). */
    val isForbidden: Boolean = false,
    val navigateToPending: Boolean = false,
) {
    /** Shown on the segment only while the list is what the server said; never a stale or guessed 0. */
    val count: Int? get() = opportunities.size.takeIf { !isLoading && !hasError && !isForbidden }
}

/**
 * The 단기 사역 tab of 참여. It does not load on creation: the screen refreshes it when the tab
 * is shown and whenever the screen resumes, which is how a sign-up made in the detail reaches
 * the counts here.
 */
class ServeListViewModel(
    private val repository: ServeRepository,
    private val memberRepository: MemberRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ServeListUiState())
    val uiState: StateFlow<ServeListUiState> = _uiState.asStateFlow()

    /** Bumped per request; an answer from an older request is dropped. */
    private var generation = 0
    private var pendingChecked = false

    fun refresh() {
        val request = ++generation
        _uiState.update {
            val showsRows = it.opportunities.isNotEmpty() && !it.hasError && !it.isForbidden
            it.copy(isLoading = !showsRows, hasError = false, isForbidden = false)
        }
        viewModelScope.launch {
            val result = repository.getOpportunities()
            if (request != generation) return@launch
            when (result) {
                is ServeResult.Success ->
                    _uiState.update { it.copy(isLoading = false, opportunities = result.data) }
                ServeResult.Forbidden -> {
                    _uiState.update { it.copy(isLoading = false, opportunities = emptyList(), isForbidden = true) }
                    redirectIfPending()
                }
                // A failed reload must not leave the old counts looking current.
                ServeResult.NotFound, ServeResult.Failed ->
                    _uiState.update { it.copy(isLoading = false, opportunities = emptyList(), hasError = true) }
            }
        }
    }

    fun onPendingNavigationHandled() {
        _uiState.update { it.copy(navigateToPending = false) }
    }

    private suspend fun redirectIfPending() {
        if (pendingChecked) return
        pendingChecked = true
        if (memberRepository.isPending()) _uiState.update { it.copy(navigateToPending = true) }
    }
}
