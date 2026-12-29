package com.hanmaum.dn.mobile.features.events.presentation

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.hanmaum.dn.mobile.core.i18n.KoStrings
import com.hanmaum.dn.mobile.core.i18n.ProvideAppLanguage
import com.hanmaum.dn.mobile.core.presentation.theme.AppTheme
import com.hanmaum.dn.mobile.features.events.FakeEventRsvpPreferences
import com.hanmaum.dn.mobile.features.events.FakeEventRsvpRepository
import com.hanmaum.dn.mobile.features.events.domain.model.EventRsvp
import com.hanmaum.dn.mobile.features.events.domain.model.RsvpStatus
import com.hanmaum.dn.mobile.features.notification.FakeReadInbox
import com.hanmaum.dn.mobile.features.notification.SessionTokens
import com.hanmaum.dn.mobile.features.notification.domain.NotificationReadReceipts
import kotlin.test.Test
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** What a member sees after tapping the notification of an RSVP. */
@OptIn(ExperimentalTestApi::class)
class RsvpScreenTest {
    private val repository = FakeEventRsvpRepository()

    @Test
    fun `the RSVP of the notification is scrolled into view`() = runComposeUiTest {
        repository.activeResult = Result.success((1..12).map(::event))
        show(highlightedId = "e12")

        onNodeWithText("행사 12").assertIsDisplayed()
        onNodeWithText("행사 1").assertIsNotDisplayed()
        onNodeWithText(KoStrings.rsvpClosedTitle).assertDoesNotExist()
    }

    @Test
    fun `an answered RSVP is scrolled into view too`() = runComposeUiTest {
        repository.activeResult = Result.success((1..12).map(::event) + event(13).copy(myStatus = RsvpStatus.GOING))
        show(highlightedId = "e13")

        onNodeWithText("행사 13").assertIsDisplayed()
    }

    @Test
    fun `a closed RSVP is announced above the open ones`() = runComposeUiTest {
        repository.activeResult = Result.success(listOf(event(1)))
        show(highlightedId = "expired")

        onNodeWithText(KoStrings.rsvpClosedTitle).assertIsDisplayed()
        onNodeWithText("행사 1").assertIsDisplayed()
    }

    @Test
    fun `a closed RSVP is announced when nothing else is open`() = runComposeUiTest {
        show(highlightedId = "expired")

        onNodeWithText(KoStrings.rsvpClosedTitle).assertIsDisplayed()
        onNodeWithText(KoStrings.rsvpEmpty).assertIsDisplayed()
    }

    @Test
    fun `a failed load offers a retry instead of calling the RSVP closed`() = runComposeUiTest {
        repository.activeResult = Result.failure(IllegalStateException("offline"))
        show(highlightedId = "e1")

        onNodeWithText(KoStrings.rsvpClosedTitle).assertDoesNotExist()
        onNodeWithText(KoStrings.errorTitle).assertIsDisplayed()
    }

    @Test
    fun `an unreadable RSVP offers a retry above the open ones`() = runComposeUiTest {
        repository.activeResult = Result.success(listOf(event(1)))
        repository.unreadableIds = setOf("e2")
        show(highlightedId = "e2")

        onNodeWithText(KoStrings.rsvpClosedTitle).assertDoesNotExist()
        onNodeWithText(KoStrings.rsvpUnreadable).assertIsDisplayed()
        onNodeWithText("행사 1").assertIsDisplayed()

        repository.activeResult = Result.success(listOf(event(1), event(2)))
        repository.unreadableIds = emptySet()
        onNodeWithText(KoStrings.errorRetry).performClick()
        waitForIdle()

        onNodeWithText(KoStrings.rsvpUnreadable).assertDoesNotExist()
        onNodeWithText("행사 2").assertIsDisplayed()
    }

    @Test
    fun `an unreadable RSVP on its own is a load error and not an empty list`() = runComposeUiTest {
        repository.unreadableIds = setOf("e1")
        show(highlightedId = "e1")

        onNodeWithText(KoStrings.errorTitle).assertIsDisplayed()
        onNodeWithText(KoStrings.rsvpEmpty).assertDoesNotExist()
    }

    @Test
    fun `opened from the menu nothing is announced`() = runComposeUiTest {
        show(highlightedId = null)

        onNodeWithText(KoStrings.rsvpClosedTitle).assertDoesNotExist()
    }

    private fun ComposeUiTest.show(highlightedId: String?) {
        val receipts = NotificationReadReceipts(FakeReadInbox(), SessionTokens())
        val viewModel = EventRsvpViewModel(repository, FakeEventRsvpPreferences(), receipts)
        setContent {
            ProvideAppLanguage(KoStrings) {
                AppTheme(darkTheme = true) {
                    RsvpScreen(onBackClick = {}, highlightedId = highlightedId, viewModel = viewModel)
                }
            }
        }
        waitForIdle()
    }

    private fun event(number: Int): EventRsvp {
        val start = Instant.parse("2026-12-01T09:00:00Z")
        return EventRsvp("e$number", "행사 $number", start, start + (30 + number).days, announcementId = null)
    }
}
