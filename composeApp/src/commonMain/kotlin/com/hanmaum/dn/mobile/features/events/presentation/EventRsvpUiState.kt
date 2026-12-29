package com.hanmaum.dn.mobile.features.events.presentation

import com.hanmaum.dn.mobile.core.i18n.UiMessage
import com.hanmaum.dn.mobile.features.events.domain.model.EventRsvp
import com.hanmaum.dn.mobile.features.events.domain.model.RsvpStatus

data class EventRsvpUiState(
    val isLoading: Boolean = true,
    /** Every RSVP whose response window is open right now. */
    val events: List<EventRsvp> = emptyList(),
    /** Open as well, but the server's entry could not be read. */
    val unreadableIds: Set<String> = emptySet(),
    /** Shown as the bottom sheet over Home; false once dismissed or answered. */
    val visible: Boolean = false,
    /** publicId of the answer currently in flight. */
    val respondingTo: String? = null,
    val rowErrors: Map<String, UiMessage> = emptyMap(),
    val error: UiMessage? = null,
) {
    /** Unanswered and MAYBE, soonest deadline first. */
    val pending: List<EventRsvp>
        get() = events.filter { it.isPending }.sortedBy { it.windowEnd }

    val answered: List<EventRsvp>
        get() = events.filterNot { it.isPending }.sortedBy { it.windowEnd }

    /** The one event the sheet asks about: the soonest without any answer. */
    val sheetEvent: EventRsvp?
        get() = pending.firstOrNull { it.myStatus == null }

    /**
     * True once a successful load does not list [publicId]: its response window is over or not
     * open yet, or the event was withdrawn. The server lists open RSVPs only and gives no reason.
     */
    fun isClosed(publicId: String): Boolean =
        !isLoading && error == null && publicId !in unreadableIds && events.none { it.publicId == publicId }

    val pendingCount: Int get() = pending.size
    val goingCount: Int get() = events.count { it.myStatus == RsvpStatus.GOING }
    val notGoingCount: Int get() = events.count { it.myStatus == RsvpStatus.NOT_GOING }
}
