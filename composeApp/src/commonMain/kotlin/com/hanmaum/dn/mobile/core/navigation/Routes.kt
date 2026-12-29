package com.hanmaum.dn.mobile.core.navigation

import kotlinx.serialization.Serializable

@Serializable object SplashRoute
/**
 * [notice] is a code, never a sentence: routes are persisted across process
 * death and a literal message would be frozen in the language it was written
 * in. The screen resolves it through LocalStrings.
 */
@Serializable data class LoginRoute(val notice: String? = null) {
    companion object {
        /** Registered, but the email must be confirmed before signing in. */
        const val NOTICE_VERIFY_EMAIL = "VERIFY_EMAIL"
        /** Registered; the automatic sign-in did not go through. */
        const val NOTICE_REGISTERED = "REGISTERED"
        /** The member deleted their account and was signed out (HDT-277). */
        const val NOTICE_ACCOUNT_DELETED = "ACCOUNT_DELETED"
    }
}
@Serializable object RegisterRoute
@Serializable object PendingRoute
@Serializable object RejectedRoute
@Serializable object HomeRoute
@Serializable object AboutRoute
@Serializable object MenuRoute
@Serializable data class BulletinRoute(val date: String? = null)
@Serializable object AnnouncementListRoute
@Serializable data class AnnouncementDetailRoute(val id: String, val fromNotifications: Boolean = false)
@Serializable object ProfileRoute
@Serializable object ProfileEditRoute
@Serializable object FaithLifeRoute
@Serializable object MinistryListRoute
@Serializable data class MinistryDetailRoute(val publicId: String)
@Serializable object CommunityRoute
@Serializable object FloorPlanRoute
@Serializable object AttendanceRoute
@Serializable object AttendanceHistoryRoute
/** [publicId] is the RSVP a notification is about: the list points it out, or says it is closed. */
@Serializable data class RsvpRoute(val publicId: String? = null)
@Serializable object AlbumsRoute
@Serializable data class AlbumDetailRoute(val pcloudCode: String, val albumName: String)
@Serializable data class PhotoViewerRoute(val photoUrl: String)
@Serializable object CalendarRoute
@Serializable object NotificationsRoute
@Serializable object SettingsRoute

@Serializable object NurtureListRoute
@Serializable object ServeListRoute

@Serializable data class NurtureDetailRoute(val publicId: String)

/** 단기 사역 detail; only the public id travels, everything else is read fresh from the server. */
@Serializable data class ServeDetailRoute(val publicId: String)

/**
 * 프로필 → 나의 신청 확인하기: what the member has applied for, 양육 and 사역 in one
 * screen with a segmented toggle. Entries open the matching detail page.
 */
@Serializable object MyApplicationsRoute
