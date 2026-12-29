package com.hanmaum.dn.mobile.features.events

import com.hanmaum.dn.mobile.features.events.domain.model.ActiveRsvps
import com.hanmaum.dn.mobile.features.events.domain.model.CheckInResult
import com.hanmaum.dn.mobile.features.events.domain.model.EventRsvp
import com.hanmaum.dn.mobile.features.events.domain.model.EventRsvpCheckIn
import com.hanmaum.dn.mobile.features.events.domain.model.RespondResult
import com.hanmaum.dn.mobile.features.events.domain.model.RsvpStatus
import com.hanmaum.dn.mobile.features.events.domain.repository.EventRsvpRepository
import kotlinx.coroutines.CompletableDeferred

class FakeEventRsvpRepository : EventRsvpRepository {
    var activeResult: Result<List<EventRsvp>> = Result.success(emptyList())
    var unreadableIds: Set<String> = emptySet()

    /** Per-event override; falls back to echoing the requested status. */
    val respondResults: MutableMap<String, RespondResult> = mutableMapOf()
    val respondCalls = mutableListOf<Pair<String, RsvpStatus>>()

    var defaultCheckIn: CheckInResult =
        CheckInResult.Success(EventRsvpCheckIn("e1", "행사", "2026-07-12T10:00:00+09:00"))
    val checkInResults: MutableMap<String, CheckInResult> = mutableMapOf()
    var checkInCallCount = 0

    /** Holds the next load or answer back; what it returns is fixed when it is asked for. */
    var holdLoad: CompletableDeferred<Unit>? = null
    var holdRespond: CompletableDeferred<Unit>? = null

    override suspend fun getActiveRsvps(): Result<ActiveRsvps> {
        val result = activeResult.map { ActiveRsvps(it, unreadableIds) }
        holdLoad?.also { holdLoad = null }?.await()
        return result
    }

    override suspend fun respond(publicId: String, status: RsvpStatus): RespondResult {
        respondCalls += publicId to status
        val result = respondResults[publicId] ?: RespondResult.Success(status)
        holdRespond?.also { holdRespond = null }?.await()
        return result
    }

    override suspend fun checkIn(publicId: String): CheckInResult {
        checkInCallCount++
        return checkInResults[publicId] ?: defaultCheckIn
    }
}
