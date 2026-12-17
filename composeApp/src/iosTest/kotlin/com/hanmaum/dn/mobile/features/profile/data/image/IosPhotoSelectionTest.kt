package com.hanmaum.dn.mobile.features.profile.data.image

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class IosPhotoSelectionTest {
    @Test
    fun delayedPresentationAllowsUnhurriedSelection() = runTest {
        val selection = CompletableDeferred<String>()
        var attached = false
        launch {
            delay(100)
            attached = true
            delay(60_000)
            selection.complete("photo")
            assertFalse(selection.complete("cancel"))
        }
        assertEquals("photo", awaitPhotoSelection(selection) { attached })
    }

    @Test
    fun cancellationBeforeFirstFrameIsDelivered() = runTest {
        val selection = CompletableDeferred<String>()
        launch { selection.complete("cancel") }
        assertEquals("cancel", awaitPhotoSelection(selection) { false })
    }

    @Test
    fun rejectedPresentationDoesNotBlockAnotherAttempt() = runTest {
        assertNull(awaitPhotoSelection(CompletableDeferred<String>()) { false })
        assertEquals("photo", awaitPhotoSelection(CompletableDeferred("photo")) { true })
    }
}
