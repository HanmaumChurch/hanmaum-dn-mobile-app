package com.hanmaum.dn.mobile.features.events.domain.model

/** Every RSVP the server lists as open right now. */
data class ActiveRsvps(
    val events: List<EventRsvp>,
    /** Listed too, but the entry could not be read. These are open, not closed or withdrawn. */
    val unreadableIds: Set<String> = emptySet(),
)
