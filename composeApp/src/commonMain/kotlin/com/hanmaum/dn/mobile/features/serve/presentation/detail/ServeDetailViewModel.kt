package com.hanmaum.dn.mobile.features.serve.presentation.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hanmaum.dn.mobile.features.member.domain.repository.MemberRepository
import com.hanmaum.dn.mobile.features.notification.domain.NotificationReadReceipts
import com.hanmaum.dn.mobile.features.serve.domain.model.RegisterResult
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeOpportunityDetail
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeResult
import com.hanmaum.dn.mobile.features.serve.domain.repository.ServeRepository
import com.hanmaum.dn.mobile.features.serve.presentation.isPending
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A page-wide state that replaces the detail. */
enum class ServeDetailProblem { NOT_FOUND, FORBIDDEN, FAILED }

/** A refusal the server confirmed on sign-up, shown before the reload brings the new detail. */
enum class ServeRefusal { FULL, STARTED, CANCELLED }

/** What the sign-up area shows, in this priority. */
enum class ServeAction { CANCELLED, REGISTERED, STARTED, FULL, OPEN }

data class ServeDetailUiState(
    val isLoading: Boolean = true,
    val detail: ServeOpportunityDetail? = null,
    val problem: ServeDetailProblem? = null,
    val isRegistering: Boolean = false,
    /** The sign-up got no usable answer. Retrying is the same idempotent call. */
    val registerFailed: Boolean = false,
    val refusal: ServeRefusal? = null,
    /** The reload after a refusal failed; the refusal stays and the reload can be retried. */
    val refreshFailed: Boolean = false,
    val navigateToPending: Boolean = false,
) {
    /**
     * Cancelled → registered → started → full → open. A cancellation wins over everything: nobody
     * should come in vain. The member's own sign-up is next, so it stays visible after the start
     * and on a full opportunity. Only the server decides "started"; the device clock never does.
     */
    val action: ServeAction?
        get() {
            val d = detail ?: return null
            return when {
                d.cancelled || refusal == ServeRefusal.CANCELLED -> ServeAction.CANCELLED
                d.registered -> ServeAction.REGISTERED
                d.hasStarted || refusal == ServeRefusal.STARTED -> ServeAction.STARTED
                d.isFull || refusal == ServeRefusal.FULL -> ServeAction.FULL
                else -> ServeAction.OPEN
            }
        }

    /**
     * The count that may be shown as current. A refusal contradicts the loaded count until a
     * reload brings a new detail, so it is null while that reload runs or after it failed.
     */
    val confirmedCount: Long?
        get() = detail?.registrationCount?.takeIf { refusal == null && !refreshFailed }

    val canRegister: Boolean get() = action == ServeAction.OPEN && !isRegistering && problem == null
}

class ServeDetailViewModel(
    private val publicId: String,
    private val repository: ServeRepository,
    private val memberRepository: MemberRepository,
    private val readReceipts: NotificationReadReceipts,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ServeDetailUiState())
    val uiState: StateFlow<ServeDetailUiState> = _uiState.asStateFlow()

    /** Bumped per request; a sign-up answer also outdates a detail read still in flight. */
    private var generation = 0
    private var pendingChecked = false

    init {
        load()
    }

    /** First load, and the retry of a page that failed to load. */
    fun load() {
        // A read now would outdate the sign-up in flight and leave it running forever.
        if (_uiState.value.isRegistering) return
        _uiState.update { it.copy(isLoading = it.detail == null, problem = null, refreshFailed = false) }
        fetch()
    }

    fun register() {
        // Checked and set before launching, so a second tap in the same frame finds it running.
        if (!_uiState.value.canRegister) return
        val request = ++generation
        _uiState.update { it.copy(isRegistering = true, registerFailed = false) }
        viewModelScope.launch {
            val result = repository.register(publicId)
            if (request != generation) return@launch
            when (result) {
                is RegisterResult.Success -> _uiState.update {
                    it.copy(isRegistering = false, detail = result.detail, refusal = null, refreshFailed = false)
                }
                RegisterResult.Full -> refused(ServeRefusal.FULL)
                RegisterResult.Started -> refused(ServeRefusal.STARTED)
                RegisterResult.Cancelled -> refused(ServeRefusal.CANCELLED)
                RegisterResult.NotFound ->
                    _uiState.update { it.copy(isRegistering = false, problem = ServeDetailProblem.NOT_FOUND) }
                RegisterResult.Forbidden -> {
                    _uiState.update { it.copy(isRegistering = false, problem = ServeDetailProblem.FORBIDDEN) }
                    redirectIfPending()
                }
                RegisterResult.Failed ->
                    _uiState.update { it.copy(isRegistering = false, registerFailed = true) }
            }
        }
    }

    /** Retries the reload after a refusal; the refusal stays on screen meanwhile. */
    fun refresh() {
        if (_uiState.value.isRegistering) return
        _uiState.update { it.copy(refreshFailed = false) }
        fetch()
    }

    fun onPendingNavigationHandled() {
        _uiState.update { it.copy(navigateToPending = false) }
    }

    private fun refused(refusal: ServeRefusal) {
        _uiState.update { it.copy(isRegistering = false, refusal = refusal) }
        fetch()
    }

    private fun fetch() {
        val request = ++generation
        viewModelScope.launch {
            val result = repository.getOpportunity(publicId)
            // The server answers again: deliver what was opened offline, usually this page's own tap.
            if (result != ServeResult.Failed) launch { readReceipts.retryOpen() }
            if (request != generation) return@launch
            when (result) {
                // Fresh server data: the normal priority applies again.
                is ServeResult.Success -> _uiState.update {
                    it.copy(isLoading = false, detail = result.data, refusal = null, refreshFailed = false)
                }
                ServeResult.NotFound ->
                    _uiState.update { it.copy(isLoading = false, problem = ServeDetailProblem.NOT_FOUND) }
                ServeResult.Forbidden -> {
                    _uiState.update { it.copy(isLoading = false, problem = ServeDetailProblem.FORBIDDEN) }
                    redirectIfPending()
                }
                ServeResult.Failed -> _uiState.update {
                    if (it.detail == null) {
                        it.copy(isLoading = false, problem = ServeDetailProblem.FAILED)
                    } else {
                        it.copy(isLoading = false, refreshFailed = true)
                    }
                }
            }
        }
    }

    private suspend fun redirectIfPending() {
        if (pendingChecked) return
        pendingChecked = true
        if (memberRepository.isPending()) _uiState.update { it.copy(navigateToPending = true) }
    }
}
