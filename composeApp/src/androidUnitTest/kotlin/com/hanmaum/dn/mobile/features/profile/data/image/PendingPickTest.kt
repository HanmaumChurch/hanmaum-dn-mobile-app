package com.hanmaum.dn.mobile.features.profile.data.image

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class PendingPickTest {

    @Test
    fun resultDeliveredAfterRecreationReachesTheWaitingPick() {
        // The same holder is handed to the recreated composition by the ViewModel store.
        val holder = PendingPick()
        val waiting = assertNotNull(holder.begin())

        holder.deliver(null)

        assertTrue(waiting.isCompleted)
        assertNull(runBlocking { waiting.await() })
    }

    @Test
    fun clearingTheStoreReleasesAPickThatIsStillOpen() {
        val holder = PendingPick()
        val waiting = assertNotNull(holder.begin())

        holder.onCleared()

        assertTrue(waiting.isCompleted)
        assertNull(runBlocking { waiting.await() })
    }

    @Test
    fun secondPickIsRefusedWhileOneIsOpenAndAllowedAfterFinish() {
        val holder = PendingPick()
        val first = assertNotNull(holder.begin())

        assertNull(holder.begin())
        holder.finish(first)

        assertNotNull(holder.begin())
    }

    @Test
    fun staleFinishDoesNotClearANewerPick() {
        val holder = PendingPick()
        val first = assertNotNull(holder.begin())
        holder.finish(first)
        val second = assertNotNull(holder.begin())

        holder.finish(first)

        assertEquals(null, holder.begin())
        assertTrue(!second.isCompleted)
    }
}
