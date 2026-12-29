package com.hanmaum.dn.mobile.features.events.presentation

import com.hanmaum.dn.mobile.core.i18n.UiMessage
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hanmaum.dn.mobile.core.domain.repository.EventRsvpPreferences
import com.hanmaum.dn.mobile.features.events.domain.model.RespondResult
import com.hanmaum.dn.mobile.features.events.domain.model.RsvpStatus
import com.hanmaum.dn.mobile.features.events.domain.repository.EventRsvpRepository
import com.hanmaum.dn.mobile.features.notification.domain.NotificationReadReceipts
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class EventRsvpViewModel(
    private val repository: EventRsvpRepository,
    private val preferences: EventRsvpPreferences,
    private val readReceipts: NotificationReadReceipts,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EventRsvpUiState())
    val uiState: StateFlow<EventRsvpUiState> = _uiState.asStateFlow()

    /** Bumped per load; only the latest one may write its list. */
    private var loadGeneration = 0

    /** Answered while the current load runs: its list may predate the answer. */
    private val answeredDuringLoad = mutableSetOf<String>()

    /**
     * Loads every open RSVP and decides whether the sheet should appear.
     *
     * The sheet offers only genuinely unanswered events that have not been put
     * off. A MAYBE has been answered — asking again on every launch would be
     * nagging, and the server's reminder covers that case instead.
     */
    fun refresh() {
        _uiState.update { state ->
            state.copy(
                isLoading = true,
                error = null,
                // Answered on the RSVP screen meanwhile, which has its own ViewModel: the list
                // here is outdated, so the sheet must not ask again until the new one is there.
                visible = state.visible && state.sheetEvent?.let { !preferences.isHandled(it.publicId) } == true,
            )
        }
        val generation = ++loadGeneration
        answeredDuringLoad.clear()
        _uiState.value.respondingTo?.let { answeredDuringLoad += it }
        viewModelScope.launch {
            val result = repository.getActiveRsvps()
            if (generation != loadGeneration) return@launch
            result.fold(
                onSuccess = { active ->
                    // The server answers again: deliver what was opened offline.
                    launch { readReceipts.retryOpen() }
                    val offerSheet = active.events.any {
                        it.myStatus == null && !preferences.isHandled(it.publicId)
                    }
                    _uiState.update { state ->
                        val answered = state.events.filter { it.publicId in answeredDuringLoad }.associateBy { it.publicId }
                        state.copy(
                            isLoading = false,
                            events = active.events.map { answered[it.publicId] ?: it },
                            unreadableIds = active.unreadableIds,
                            visible = offerSheet,
                            rowErrors = state.rowErrors.filterKeys { it in answeredDuringLoad },
                        )
                    }
                },
                onFailure = { err ->
                    // The sheet is a prompt, not a screen: never block Home on it.
                    _uiState.update {
                        it.copy(isLoading = false, error = LOAD_FAILED_MSG)
                    }
                },
            )
        }
    }

    /**
     * Applies the answer straight away and reverts if the server refuses.
     *
     * Optimistic because the tap must feel immediate, and safe because the
     * endpoint is idempotent — a retry after a dropped connection cannot create
     * a second answer.
     */
    fun respond(publicId: String, status: RsvpStatus) {
        val current = _uiState.value
        if (current.respondingTo != null) return
        val previous = current.events.firstOrNull { it.publicId == publicId } ?: return
        answeredDuringLoad += publicId

        _uiState.update { state ->
            state.copy(
                respondingTo = publicId,
                rowErrors = state.rowErrors - publicId,
                events = state.events.map {
                    if (it.publicId == publicId) it.copy(myStatus = status) else it
                },
            )
        }

        viewModelScope.launch {
            when (val result = repository.respond(publicId, status)) {
                is RespondResult.Success -> {
                    // Answered means the sheet has no more business with it.
                    preferences.markHandled(publicId)
                    _uiState.update { state ->
                        state.copy(
                            respondingTo = null,
                            events = state.events.map {
                                if (it.publicId == publicId) it.copy(myStatus = result.status) else it
                            },
                        )
                    }
                }
                RespondResult.WindowClosed -> revert(publicId, previous, WINDOW_CLOSED_MSG)
                RespondResult.Failed -> revert(publicId, previous, FAILED_MSG)
            }
        }
    }

    private fun revert(
        publicId: String,
        previous: com.hanmaum.dn.mobile.features.events.domain.model.EventRsvp,
        message: UiMessage,
    ) {
        _uiState.update { state ->
            state.copy(
                respondingTo = null,
                rowErrors = state.rowErrors + (publicId to message),
                events = state.events.map { if (it.publicId == publicId) previous else it },
            )
        }
    }

    /**
     * "나중에" — a deferral, not an answer.
     *
     * Nothing is sent to the server; the event stays pending and is answered
     * later from the RSVP screen. The choice is remembered across launches so
     * the sheet does not reappear on every cold start, which is what made the
     * old prompt feel like nagging.
     */
    fun dismissSheet() {
        _uiState.value.events
            .filter { it.myStatus == null }
            .forEach { preferences.markHandled(it.publicId) }
        _uiState.update { it.copy(visible = false) }
    }

    fun clearRowError(publicId: String) {
        _uiState.update { it.copy(rowErrors = it.rowErrors - publicId) }
    }

    private companion object {
        val WINDOW_CLOSED_MSG = UiMessage.RSVP_WINDOW_CLOSED
        val FAILED_MSG = UiMessage.RSVP_SAVE_FAILED
        val LOAD_FAILED_MSG = UiMessage.RSVP_LOAD_FAILED
    }
}
