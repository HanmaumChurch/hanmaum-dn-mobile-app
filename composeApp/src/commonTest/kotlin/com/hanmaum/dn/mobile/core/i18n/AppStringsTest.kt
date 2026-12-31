package com.hanmaum.dn.mobile.core.i18n

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppStringsTest {

    @Test
    fun bellLabelsDistinguishReadAndUnreadInBothLanguages() {
        for (strings in listOf(EnStrings, KoStrings)) {
            val labels = setOf(strings.notifications, strings.unreadNotifications)
            assertEquals(2, labels.size)
            assertTrue(labels.none { it.isBlank() })
        }
    }

    @Test
    fun dnBrandIsConsistentAcrossLanguages() {
        for ((strings, brand) in listOf(EnStrings to "Hanmaum DN", KoStrings to "한마음 DN")) {
            assertEquals(brand, strings.appBrand)
            assertTrue(brand in strings.loginSubtitle)
            assertTrue(brand in strings.rejectedBody)
            assertEquals("HANMAUM DN · WEEKLY", strings.bulletin.masthead)
        }
    }

    @Test
    fun trainingAndEventsUseConsistentEnglishLabels() {
        assertEquals("Training", EnStrings.nurtureTitle)
        assertEquals("Events", EnStrings.rsvpSheetTitle)
        assertEquals("Training experience", EnStrings.nurtureFormExperienceGroup)
        assertEquals("Previous training", EnStrings.nurtureFieldHistory)
        assertEquals("Current training", EnStrings.nurtureFieldRunning)
        assertTrue("training" in EnStrings.myApplicationsMenuSubtitle)
        assertTrue("training team" in EnStrings.nurtureFormConsentBody)
    }

    @Test
    fun localizedImageFailure() {
        assertEquals("이미지를 불러올 수 없음", KoStrings.announcementImageUnavailable)
        assertEquals("Image could not be loaded", EnStrings.announcementImageUnavailable)
    }

    @Test
    fun `deleting the account names the 30 days in both languages`() {
        listOf(EnStrings, KoStrings).forEach { s ->
            assertTrue("30" in s.deleteAccountBody)
            assertTrue("30" in s.noticeAccountDeletedBody)
            listOf(
                s.settingsDeleteAccount, s.deleteAccountTitle, s.deleteAccountContinue, s.deleteAccountConfirmTitle,
                s.deleteAccountConfirmBody, s.deleteAccountConfirm, s.deleteAccountDeleting,
                s.deleteAccountUnconfirmed, s.deleteAccountRefused, s.noticeAccountDeletedTitle,
            ).forEach { assertTrue(it.isNotBlank()) }
        }
    }

    @Test
    fun `EnStrings has non-blank values for all keys`() {
        val s = EnStrings
        assertTrue(s.homeMainHall.isNotBlank())
        assertTrue(s.servicePart(1).isNotBlank())
        assertTrue(s.navMenu.isNotBlank())
        assertTrue(s.menuTitle.isNotBlank())
        assertTrue(s.menuWorship.isNotBlank())
        assertTrue(s.menuCommunity.isNotBlank())
        assertTrue(s.menuMore.isNotBlank())
        assertTrue(s.menuAttendance.isNotBlank())
        assertTrue(s.homePinned.isNotBlank())
        assertTrue(s.homeAllNews.isNotBlank())
        assertTrue(s.homeBulletin.isNotBlank())
        assertTrue(s.homeSchedule.isNotBlank())
        assertTrue(s.markQuietTime.isNotBlank())
        assertTrue(s.markRecitation.isNotBlank())
        assertTrue(s.announcementImageUnavailable.isNotBlank())
        assertTrue(s.retry.isNotBlank())
        assertTrue(s.save.isNotBlank())
        assertTrue(s.cancel.isNotBlank())
        assertTrue(s.navHome.isNotBlank())
        assertTrue(s.navAlbum.isNotBlank())
        assertTrue(s.profileLogout.isNotBlank())
        assertTrue(s.profileEditSubtitle.isNotBlank())
        assertTrue(s.profileFaithSubtitle.isNotBlank())
        assertTrue(s.myApplicationsMenuSubtitle.isNotBlank())
        assertTrue(s.selectLanguage.isNotBlank())
        assertTrue(s.list.isNotBlank())
        assertTrue(s.stairs.isNotBlank())
        assertTrue(s.mapView.isNotBlank())
        assertTrue(s.findRoom.isNotBlank())
        assertTrue(s.closeRoom.isNotBlank())
        assertEquals(13, s.months.size)
        assertTrue(s.months[1].isNotBlank())
        assertTrue(s.ministryListTitle.isNotBlank())
        assertTrue(s.ministryAbout.isNotBlank())
        assertTrue(s.ministryContact.isNotBlank())
    }

    @Test
    fun `KoStrings has non-blank values for all keys`() {
        val s = KoStrings
        assertTrue(s.homeMainHall.isNotBlank())
        assertTrue(s.servicePart(1).isNotBlank())
        assertTrue(s.navMenu.isNotBlank())
        assertTrue(s.menuTitle.isNotBlank())
        assertTrue(s.menuWorship.isNotBlank())
        assertTrue(s.menuCommunity.isNotBlank())
        assertTrue(s.menuMore.isNotBlank())
        assertTrue(s.menuAttendance.isNotBlank())
        assertTrue(s.homePinned.isNotBlank())
        assertTrue(s.homeAllNews.isNotBlank())
        assertTrue(s.homeBulletin.isNotBlank())
        assertTrue(s.homeSchedule.isNotBlank())
        assertTrue(s.markQuietTime.isNotBlank())
        assertTrue(s.markRecitation.isNotBlank())
        assertTrue(s.announcementImageUnavailable.isNotBlank())
        assertTrue(s.retry.isNotBlank())
        assertTrue(s.save.isNotBlank())
        assertTrue(s.back.isNotBlank())
        assertTrue(s.navHome.isNotBlank())
        assertTrue(s.profileEditSubtitle.isNotBlank())
        assertTrue(s.profileFaithSubtitle.isNotBlank())
        assertTrue(s.myApplicationsMenuSubtitle.isNotBlank())
        assertTrue(s.selectLanguage.isNotBlank())
        assertTrue(s.list.isNotBlank())
        assertTrue(s.stairs.isNotBlank())
        assertTrue(s.mapView.isNotBlank())
        assertTrue(s.findRoom.isNotBlank())
        assertTrue(s.closeRoom.isNotBlank())
        assertTrue(s.checkStatus.isNotBlank())
        assertEquals("년", s.yearSuffix)
        assertEquals(13, s.months.size)
        assertTrue(s.months[1].isNotBlank())
        assertTrue(s.ministryListTitle.isNotBlank())
        assertEquals("소개", s.ministryAbout)
        assertEquals("일정", s.ministrySchedule)
    }

    @Test
    fun `AppLocale entries cover only EN and KO`() {
        val codes = AppLocale.entries.map { it.code }
        assertTrue(codes.contains("en"))
        assertTrue(codes.contains("ko"))
        assertEquals(setOf("en", "ko"), codes.toSet())
    }

    @Test
    fun `AppLocale nativeNames are non-blank`() {
        AppLocale.entries.forEach { locale ->
            assertTrue(locale.nativeName.isNotBlank(), "nativeName blank for $locale")
        }
    }

    @Test
    fun `time together renders all four branches in every language`() {
        // The profile tile (#114) is the visible output of membershipDuration.
        // Each language breaks the units differently so each gets its own row.
        listOf(EnStrings, KoStrings).forEach { s ->
            assertTrue(s.profileTimeTogether.isNotBlank())
            listOf(
                s.profileTimeTogetherValue(4, 6),  // years and months
                s.profileTimeTogetherValue(4, 0),  // exact anniversary
                s.profileTimeTogetherValue(0, 8),  // first year
                s.profileTimeTogetherValue(0, 0),  // brand new member
            ).forEach { assertTrue(it.isNotBlank()) }
        }
    }

    @Test
    fun `time together drops the month part on an exact anniversary`() {
        assertEquals("4년", KoStrings.profileTimeTogetherValue(4, 0))
        assertEquals("4y", EnStrings.profileTimeTogetherValue(4, 0))
    }

    @Test
    fun `time together says something other than zero for a new member`() {
        // "0개월" would read as an error; a fresh member gets a word instead.
        listOf(EnStrings, KoStrings).forEach { s ->
            val v = s.profileTimeTogetherValue(0, 0)
            assertTrue(!v.contains("0"), "expected no zero in \"$v\"")
        }
    }
}
