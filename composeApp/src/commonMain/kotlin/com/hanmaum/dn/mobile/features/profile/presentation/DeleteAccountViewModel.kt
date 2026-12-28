package com.hanmaum.dn.mobile.features.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hanmaum.dn.mobile.features.consent.domain.repository.ConsentSessionRepository
import com.hanmaum.dn.mobile.features.member.domain.repository.AccountDeletionException
import com.hanmaum.dn.mobile.features.member.domain.repository.AccountDeletionFailure
import com.hanmaum.dn.mobile.features.member.domain.repository.AccountRepository
import com.hanmaum.dn.mobile.features.member.domain.repository.LocalMemberData
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class DeleteAccountStep {
    IDLE,

    /** First dialog: what is deleted and when. */
    EXPLAIN,

    /** Second dialog: the last question before the request. */
    CONFIRM,

    DELETING,

    /** The server confirmed; this device is still being cleaned up. */
    SIGNING_OUT,

    /** Account gone and device clean; only now may the app leave the member area. */
    DELETED,
}

data class DeleteAccountUiState(
    val step: DeleteAccountStep = DeleteAccountStep.IDLE,
    val failure: AccountDeletionFailure? = null,
) {
    val isBusy get() = step == DeleteAccountStep.DELETING || step == DeleteAccountStep.SIGNING_OUT

    /** True from the server's confirmation on, so any way to the login screen can say why. */
    val isAccountGone get() = step == DeleteAccountStep.SIGNING_OUT || step == DeleteAccountStep.DELETED
}

/**
 * Deletes the member's own account (HDT-277).
 *
 * Belongs to the app, not to the settings screen: clearing the session takes that screen
 * away before the last step, and the login screen still has to learn what happened.
 */
class DeleteAccountViewModel(
    private val accounts: AccountRepository,
    private val session: ConsentSessionRepository,
    private val localData: LocalMemberData,
) : ViewModel() {
    private val _uiState = MutableStateFlow(DeleteAccountUiState())
    val uiState: StateFlow<DeleteAccountUiState> = _uiState.asStateFlow()

    fun start() {
        if (_uiState.value.step == DeleteAccountStep.IDLE) _uiState.value = DeleteAccountUiState(DeleteAccountStep.EXPLAIN)
    }

    fun proceed() {
        if (_uiState.value.step == DeleteAccountStep.EXPLAIN) _uiState.value = DeleteAccountUiState(DeleteAccountStep.CONFIRM)
    }

    fun cancel() {
        val state = _uiState.value
        if (!state.isBusy && !state.isAccountGone) _uiState.value = DeleteAccountUiState()
    }

    fun confirm() {
        // Set before the coroutine starts, so a second tap finds the step already taken.
        if (_uiState.value.step != DeleteAccountStep.CONFIRM) return
        _uiState.value = DeleteAccountUiState(DeleteAccountStep.DELETING)
        viewModelScope.launch {
            // Once sent, the request is seen through: an account deleted on the server must
            // not leave a signed-in device behind.
            withContext(NonCancellable) { delete() }
        }
    }

    /** Someone signed in again; what happened to the previous account is over. */
    fun onLoginLeft() {
        if (_uiState.value.step == DeleteAccountStep.DELETED) _uiState.value = DeleteAccountUiState()
    }

    private suspend fun delete() {
        accounts.deleteMyAccount().onSuccess {
            _uiState.value = DeleteAccountUiState(DeleteAccountStep.SIGNING_OUT)
            localData.clear()
            // Face ID holds a sealed token of an account that no longer exists.
            session.logout(forgetBiometric = true)
            _uiState.value = DeleteAccountUiState(DeleteAccountStep.DELETED)
        }.onFailure { error ->
            _uiState.value = DeleteAccountUiState(
                step = DeleteAccountStep.CONFIRM,
                failure = (error as? AccountDeletionException)?.failure ?: AccountDeletionFailure.UNCONFIRMED,
            )
        }
    }
}
