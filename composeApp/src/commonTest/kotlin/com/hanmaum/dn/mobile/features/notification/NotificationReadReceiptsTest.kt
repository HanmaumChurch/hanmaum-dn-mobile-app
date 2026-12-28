package com.hanmaum.dn.mobile.features.notification

import com.hanmaum.dn.mobile.features.notification.domain.NotificationReadReceipts
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NotificationReadReceiptsTest {
    private val inbox = FakeReadInbox()
    private val tokens = SessionTokens().apply { signIn("member") }
    private val receipts = NotificationReadReceipts(inbox, tokens)

    @Test
    fun `a delivered receipt is not sent again`() = runTest {
        receipts.markRead("n1")
        receipts.retryOpen()

        assertEquals(listOf("n1"), inbox.attempts)
        assertFalse(receipts.isOpen("n1"))
    }

    @Test
    fun `a failed receipt stays open until a retry gets through`() = runTest {
        inbox.offline = true
        receipts.markRead("n1")
        receipts.retryOpen()
        assertTrue(receipts.isOpen("n1"))

        inbox.offline = false
        receipts.retryOpen()

        assertEquals(setOf("n1"), inbox.read)
        assertFalse(receipts.isOpen("n1"))
    }

    @Test
    fun `a retry while the first attempt still hangs is made up for once it fails`() = runTest {
        val timeout = CompletableDeferred<Unit>()
        inbox.offline = true
        inbox.hold = timeout
        launch { receipts.markRead("n1") }
        advanceUntilIdle()

        inbox.offline = false
        receipts.retryOpen()
        assertEquals(1, inbox.attempts.size, "not sent twice at the same time")
        timeout.complete(Unit)
        advanceUntilIdle()

        assertEquals(setOf("n1"), inbox.read)
    }

    @Test
    fun `a cancelled caller leaves the receipt open`() = runTest {
        inbox.hold = CompletableDeferred()
        val screen = launch { receipts.markRead("n1") }
        advanceUntilIdle()
        screen.cancel()
        advanceUntilIdle()

        receipts.retryOpen()

        assertEquals(setOf("n1"), inbox.read)
    }

    @Test
    fun `a receipt is never sent for another member`() = runTest {
        inbox.offline = true
        receipts.markRead("n1")
        inbox.offline = false
        tokens.signIn("someone else")

        receipts.retryOpen()
        assertFalse(receipts.isOpen("n1"))
        tokens.signIn("member")
        receipts.retryOpen()

        assertEquals(emptySet(), inbox.read)
    }

    @Test
    fun `a logout while the first attempt hangs ends it`() = runTest {
        val timeout = CompletableDeferred<Unit>()
        inbox.offline = true
        inbox.hold = timeout
        launch { receipts.markRead("n1") }
        advanceUntilIdle()
        receipts.retryOpen()

        tokens.clear()
        receipts.clear()
        inbox.offline = false
        timeout.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf("n1"), inbox.attempts)
    }

    @Test
    fun `without a session nothing is sent`() = runTest {
        tokens.clear()
        receipts.markRead("n1")

        assertEquals(emptyList(), inbox.attempts)
    }
}
