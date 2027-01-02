package com.hanmaum.dn.mobile.core.i18n

import com.hanmaum.dn.mobile.features.consent.domain.model.ConsentProblem
import kotlinx.datetime.LocalDate

interface AppStrings {
    val consentTitle: String
    val consentLabel: String
    val consentDetail: String
    val consentPolicy: String
    val consentWithdrawalHint: String
    val consentMissingTitle: String
    val consentMissingBody: String
    val consentOutdatedTitle: String
    val consentOutdatedBody: String
    val consentLoading: String
    val consentLoadFailed: String
    val consentSaveFailed: String
    val consentUnavailable: String
    val consentLinkFailed: String
    val consentRetry: String
    val consentContinueLabel: String
    val consentSaving: String
    val consentGranted: String
    fun consentRecord(date: String, version: String): String
    val consentContact: String
    val consentController: String
    val consentWithdraw: String
    val consentWithdrawTitle: String
    val consentWithdrawBody: String
    val consentWithdrawFailed: String
    fun consentVersion(version: String): String
    fun consentNewVersion(version: String): String
    fun consentPreviousVersion(version: String): String
    fun consentProblem(problem: ConsentProblem): String
    val bulletin: BulletinStrings
    val languageTag: String
    val homeMainHall: String
    fun servicePart(number: Int): String
    val navMenu: String
    val menuTitle: String
    val menuWorship: String
    val menuCommunity: String
    val menuMore: String
    val menuAttendance: String
    val menuFaithLife: String get() = faithLifeTitle
    val menuApplications: String get() = myApplicationsTitle
    val homePinned: String
    val homeAllNews: String
    val homeBulletin: String
    val homeSchedule: String
    val attendanceSlideToCheckIn: String
    val fullWeekdays: List<String>
    val initialLanguageHint: String
    val registerKoreanNameHint: String
    val registerLastNameExample: String
    val registerFirstNameExample: String
    val loginBrowserHelp: String
    // App-owned copy shared across screens
    val appBrand: String
    val splashTagline: String
    val loginWelcome: String
    val loginSubtitle: String
    fun appVersion(version: String): String
    fun currentAppVersion(version: String): String
    val loginCheckingProfile: String
    val loginAgain: String
    val loginFailedTitle: String
    val loginBusy: String
    val loginWithAccount: String
    val loginNoAccount: String
    val newsAll: String
    val categoryNotice: String
    val categoryReleaseNote: String
    val categoryEvent: String
    val labelWhen: String
    val churchOffice: String
    val authorAdmin: String
    val imageDescription: String
    val announcementImageUnavailable: String
    val nextService: String
    val nothingScheduled: String
    val attendanceThisMonth: String
    val communityTitle: String
    val communityBody: String
    val communityNotify: String
    val rsvpNeedsAnswer: String
    val rsvpByDeadline: String
    val rsvpAnswered: String
    val rsvpCanChange: String
    val rsvpNotGoing: String
    val rsvpMaybe: String
    val rsvpGoingNote: String
    val rsvpNotGoingNote: String
    val rsvpMaybeNote: String
    val rsvpReminderWeek: String
    val rsvpEmpty: String
    val rsvpEmptyBody: String
    val rsvpClosedTitle: String
    val rsvpClosedBody: String
    val rsvpUnreadable: String
    val profileEdit: String
    val profileEditSubtitle: String
    val profileFaithSubtitle: String
    val attendanceThisYear: String
    val profileMinistries: String
    val profileChangePhoto: String
    val profilePhoto: String
    val profilePhotoNone: String
    val profileCropTitle: String
    val profileCropHint: String
    val profileCropDone: String
    val profilePhotoTooSmall: String
    val profilePhotoChoose: String
    val profilePhotoChooseOther: String
    val profilePhotoRemove: String
    val profilePhotoSavesItself: String
    val profilePhotoUnsaved: String
    val profilePhotoPreparing: String
    val profilePhotoUploadingIndeterminate: String
    val profilePhotoProcessing: String
    val profilePhotoDeleting: String
    val profilePhotoChecking: String
    val profilePhotoUncertain: String
    val profilePhotoRecheck: String
    val profileMissing: String
    val profilePhotoOffline: String
    val profilePhotoDeleteTitle: String
    val profilePhotoDeleteBody: String
    val profilePhotoDeleteConfirm: String
    val profilePhotoErrorTooLarge: String
    val profilePhotoErrorUnsupported: String
    val profilePhotoErrorInvalid: String
    val profilePhotoErrorStorage: String
    val profilePhotoErrorNetwork: String
    val profilePhotoErrorAuth: String
    val profilePhotoErrorDenied: String
    val profilePhotoErrorUnavailable: String
    val profilePhotoErrorUnreadable: String
    val profilePhotoErrorUnknown: String
    fun profilePhotoUploading(percent: Int): String
    val profileEditable: String
    val profileChurchManaged: String
    val profileContactPrefix: String
    val profileContactSuffix: String
    val calendarMonthView: String
    val attendanceYear: String
    val attendanceRate: String
    val attendanceRecent: String
    val hidePassword: String
    val showPassword: String
    // Shared actions
    val retry: String
    val back: String
    val save: String
    val cancel: String
    val confirm: String
    val saving: String
    val errorOccurred: String
    val settingsGroupDisplay: String
    val settingsGroupSignIn: String
    val settingsGroupPrivacy: String
    val settingsGroupNotifications: String
    val settingsPushDesc: String
    val settingsThemeSubtitle: String
    val settingsLocationDenied: String
    val settingsDeleteAccount: String
    val deleteAccountTitle: String
    val deleteAccountBody: String
    val deleteAccountContinue: String
    val deleteAccountConfirmTitle: String
    val deleteAccountConfirmBody: String
    val deleteAccountConfirm: String
    val deleteAccountDeleting: String
    val deleteAccountUnconfirmed: String
    val deleteAccountRefused: String
    val errorTitle: String
    val errorBody: String
    val errorRetry: String
    val errorGoHome: String
    // Register form validation
    val errorRequired: String
    val errorInvalidEmail: String
    val errorPasswordRequirements: String
    val errorDateIncomplete: String
    val errorDateInvalid: String
    val errorInvalidPostcode: String
    val errorInvalidCity: String
    val errorInvalidHouseNumber: String
    val registerEmailAlreadyRegistered: String
    val registerFailed: String
    val registerSuccessLogin: String
    // Notice carried to the login screen after registering (#168)
    val noticeRegisteredTitle: String
    val noticeVerifyEmailBody: String
    val noticeRegisteredBody: String
    val noticeAccountDeletedTitle: String
    val noticeAccountDeletedBody: String
    // Attendance history list (#110)
    val attendancePresent: String
    val attendanceAbsent: String
    val attendanceNoRecords: String
    // 행사 참석 entry on 출석 현황 (#163)
    val rsvpPendingCount: String
    val rsvpAllAnswered: String
    val rsvpPendingHint: String
    val rsvpAllAnsweredHint: String
    // Attendance history calendar (#164)
    val attendanceHistoryTitle: String
    val attendanceViewAll: String
    val attendanceDayServices: String
    val attendanceCount: String
    val attendanceNoneThisDay: String
    val attendanceLoadFailed: String
    // Check-in refused with 403 (#278)
    val attendanceCheckInNotAllowed: String
    val attendanceRetry: String
    val attendanceCheckedInAt: String
    // Register form — chrome, field labels and the password checklist
    val registerTitle: String
    val registerHeadline: String
    val registerSubtitle: String
    val registerRequiredLegend: String
    val registerMissingRequired: String
    val registerUnavailableTitle: String
    val registerUnavailableBody: String
    /** Contact sentence around the team link: prefix + [registerUnavailableTeam] + suffix. */
    val registerUnavailableContactPrefix: String
    val registerUnavailableTeam: String
    val registerUnavailableContactSuffix: String
    val registerSubmit: String
    val registerSubmitting: String
    val fieldLastName: String
    val fieldFirstName: String
    val fieldEmail: String
    val fieldPhone: String
    val phoneCountryPickerTitle: String
    fun phoneCountryPickerPreselected(country: String): String
    val phoneCountrySearchPlaceholder: String
    val phoneCountryFrequent: String
    val phoneCountryAll: String
    val phoneCountryTapToApply: String
    val fieldPassword: String
    val fieldBirthDate: String
    val fieldIdentityStatus: String
    val identityStatusPlaceholder: String
    val identityStatusPickerTitle: String
    val identityStatusPickerHint: String
    val identityEmployee: String
    val identityUniversityStudent: String
    val identityExamPreparation: String
    val identityWorkingHoliday: String
    val identityExchangeStudent: String
    val identitySelfEmployed: String
    val identityExpatriate: String
    val identityJobSeeking: String
    val fieldWorkOrSchool: String
    val workOrSchoolPlaceholder: String
    val fieldStreet: String
    val fieldHouseNumber: String
    val fieldZipCode: String
    val fieldCity: String
    val passwordRuleLength: String
    val passwordRuleCase: String
    val passwordRuleDigit: String
    val passwordRuleSpecial: String
    val passwordRuleNotEmail: String
    // Notification permission dialog (HomeScreen)
    val laterButton: String
    val allowPermission: String
    // Bottom navigation labels
    val navHome: String
    val navNews: String
    val navCalendar: String
    val navAlbum: String
    val navProfile: String
    // Attendance
    val navAttendance: String
    // Notifications
    val notifications: String
    val unreadNotifications: String
    val notificationsTitle: String
    val backToNotifications: String
    val notificationsEmpty: String
    val notificationsReadAll: String
    val notificationsDeleteAll: String
    val notificationsDelete: String
    val moreOptions: String
    val notificationsToday: String
    val notificationsYesterday: String
    val notificationsEarlier: String
    val notificationsError: String
    val notificationTimeJustNow: String
    fun notificationTimeMinutesAgo(minutes: Int): String
    fun notificationTimeHoursAgo(hours: Int): String
    fun notificationTimeDaysAgo(days: Int): String

    // System notifications, posted outside Compose with the stored app language.
    val checkInReminder: String
    val attendanceChannelName: String
    val attendanceChannelDescription: String
    val announcementChannelName: String
    val pushPrimingTitle: String
    val pushPrimingBody: String
    val pushPrimingEnable: String
    val settingsPushToggle: String
    val settingsPushPermissionOffTitle: String
    val settingsPushOpenSystemSettings: String
    val settingsPushSaveFailed: String
    // Profile screen
    val profileLogout: String
    val profileTimeTogether: String
    val profileQtRecord: String
    val profileMemorizationRecord: String

    /**
     * The "함께한 시간" tile value. Takes years and months rather than a
     * pre-formatted string because Korean and English use different unit labels.
     */
    fun profileTimeTogetherValue(years: Int, months: Int): String
    val profileLanguage: String
    val selectLanguage: String
    val profileTheme: String
    val selectTheme: String
    val themeSystem: String
    val themeLight: String
    val themeDark: String
    val profileAppLock: String
    val appLockUnavailable: String
    val lockTitle: String
    val lockSubtitle: String
    val lockUnlockButton: String
    val lockUsePassword: String
    // Face ID sign-in
    val profileFaceIdLogin: String
    val faceIdLoginDesc: String

    /**
     * Under the Face ID switch when it cannot be used. [appLockUnavailable] used
     * to stand in for every reason, so a member who had only refused this app the
     * permission read that their phone had no Face ID at all (#229).
     */
    val faceIdDenied: String
    val biometricsUnavailableNow: String
    val faceIdSetupTitle: String
    val faceIdSetupSubtitle: String
    val loginForgotPassword: String
    val loginUseFaceId: String
    val loginSignInWithFaceId: String
    // Keep me signed in
    val profileKeepSignedIn: String
    val keepSignedInDesc: String
    // Location sharing
    val profileLocationSharing: String
    val arrivalReminder: String
    val arrivalNeedsLocation: String
    val arrivalDescription: String
    val arrivalDenied: String
    val arrivalDisclosure: String
    val locationSharingDesc: String
    // Announcement sections
    val sectionThisMonth: String
    val sectionLastMonth: String
    val sectionEarlier: String
    // Announcement no-longer-available (stale notification deep link)
    val announcementUnavailableTitle: String
    val announcementUnavailableBody: String
    val announcementUnavailableAction: String
    // Info card labels
    val labelEmail: String
    val labelPhone: String
    val labelStreet: String
    val labelHouseNumber: String
    val labelZipCode: String
    val labelCity: String
    // Ministry
    val ministryListTitle: String
    val ministryListSubtitle: String
    val ministryListEmpty: String
    // 소개
    val aboutMinistriesBody: String
    val aboutPastorsTitle: String
    val aboutPastorsBody: String
    val aboutComingSoon: String
    val newsFeatured: String
    val newsReadFull: String
    val newsDetails: String
    val newsEmpty: String
    val churchName: String
    val share: String
    /** Photo count on an album tile; {n} is replaced with the number. */
    val albumPhotoCount: String
    val attendanceServiceDayOnly: String
    /** Check-in window; {start} and {end} are replaced with times. */
    val attendanceWindow: String
    val attendanceCheckIn: String
    val attendanceNotInWindow: String
    /**
     * 사역 self-registration is off until hanmaum-dn-server#170 builds it (#248): the button
     * stays visible but inert, and these two lines say so and where to go instead.
     */
    val ministryApplyUnavailable: String
    val ministryApplyUnavailableContact: String
    val ministryAbout: String
    val ministryRequirements: String
    val ministrySchedule: String
    val ministryContact: String
    /** Meta line on a 사역 card and the detail's leader row. */
    fun ministryLeaderName(name: String): String
    val ministryNoLeader: String
    val ministryFactLeader: String
    val ministryMeetingTime: String
    val ministryPlace: String
    val ministryDetailTitle: String
    val ministryDetailEyebrow: String
    val ministryFactStatus: String
    val ministryRecruiting: String
    val ministryRecruitingClosed: String
    val ministryHeartTitle: String
    val ministryApply: String
    /** Active members of a 사역, from MinistrySummaryDto.memberCount. */
    fun ministryMemberCount(count: Int): String
    /** Shown after the email when Keycloak has not verified it (MemberResponse.emailVerified). */
    val profileEmailUnverified: String
    // Pending screen
    val checkStatus: String
    // Album
    val albumEmpty: String
    val albumsEmpty: String
    // Community
    val comingSoon: String
    // Floor plan list label
    val list: String
    // Calendar — 1-indexed (index 0 is unused empty string)
    val months: List<String>
    val yearSuffix: String
    // Pending screen
    val pendingTitle: String
    val rejectedTitle: String
    val rejectedBody: String
    val rejectedContactLabel: String
    val pendingBody: String
    // Calendar navigation & labels
    fun calendarDayEvents(day: Int): String
    fun calendarEventCount(count: Int): String
    val calendarPrevMonth: String
    val calendarNextMonth: String
    val calendarEventsThisMonth: String
    val calendarNoEvents: String
    val calendarNoEventsThisDay: String
    val calendarAllDay: String
    val calendarLoadFailed: String
    val dayHeaders: List<String>
    // Attendance
    val attendanceNoService: String
    val attendanceCheckedIn: String
    val attendanceReady: String
    val attendanceLocation: String
    // Floor plan
    val floorPlanTitle: String
    val stairs: String
    val mapView: String
    val findRoom: String
    val closeRoom: String
    // Event RSVP
    val rsvpSheetTitle: String
    val rsvpMultiHeader: String
    val rsvpAttend: String
    val rsvpAttendShort: String
    val rsvpLater: String
    val rsvpDone: String
    val rsvpAnnouncementCta: String
    fun rsvpDate(date: LocalDate, includeWeekday: Boolean): String
    fun rsvpDeadline(date: String): String
    fun rsvpRespondedOn(date: String): String
    fun rsvpReminderHint(date: String): String
    fun rsvpSheetDeadline(date: String): String
    // Settings & personal info screens
    val settingsTitle: String
    val personalInfoTitle: String
    val labelBirthDate: String
    val labelDivision: String
    val labelGroup: String
    val labelName: String
    val lockedFieldHint: String
    val profileSaved: String
    // Date picker (BirthdayField)
    val selectDate: String
    // Home · daily passage card
    val markQuietTime: String
    val markRecitation: String
    val verseTodayTitle: String
    val verseReadAction: String
    val verseWeeklyTitle: String

    /**
     * The 오늘의 말씀 card on a Sunday. The reading plan has no passage then —
     * the verses come from the sermon — and the server says so with
     * `state = SUNDAY_SERVICE` without wording it, because it is not localised
     * and the app is.
     */
    val verseSundayServiceTitle: String
    val verseSundayServiceHint: String

    /**
     * The 주간 암송 구절 card when the server has no verse to give.
     *
     * [verseWeeklyEmpty] means nothing is published anywhere; [verseWeeklyUnavailable]
     * means the church's source could not be reached. Two different facts that used to
     * look identical, because the card simply disappeared in both cases.
     */
    val verseWeeklyEmpty: String
    val verseWeeklyUnavailable: String

    /**
     * `지난 구절 · 신명기 1:33` — the last verse this device saw, shown under either
     * message above so the card is never empty-handed. The prefix is what keeps it
     * from reading as this week's.
     */
    fun verseWeeklyRemembered(reference: String): String

    /**
     * `8월 30일 ~ 9월 5일` — the week a memory verse belongs to.
     *
     * Always shown next to the reference, because the verse is not always the running
     * week's: with nothing published yet the server answers with the most recent one
     * (hanmaum-dn-server#160), and the span is what makes that honest.
     */
    fun verseWeekRange(startMonth: Int, startDay: Int, endMonth: Int, endDay: Int): String

    /**
     * Shown on the 오늘의 말씀 card when the streaks could not be read.
     *
     * Exists so that "we could not ask" stops looking exactly like "nothing
     * recorded yet" — the two used to render identically, as no bar at all.
     */
    fun verseRecordsUnavailable(reason: String): String

    /** `3/6일` under the streak pills. Total excludes days that can never be marked. */
    fun verseStreakRatio(marked: Int, total: Int): String

    /**
     * The value in the two 말씀 profile tiles.
     *
     * Language-specific for the same reason as [profileTimeTogetherValue]: the tiles
     * are a third of the row wide (~87 dp of usable width at 28 sp), where Korean's
     * `84일` fits but `84 days` and `84 Tage` do not. Those two show the bare count,
     * which is what the neighbouring 올해 출석 tile does anyway.
     */
    fun verseRecordDaysValue(days: Long): String

    // 믿음 생활
    val faithLife: FaithLifeStrings
    val faithLifeTitle: String

    // 나의 신청 (the member's own applications)
    val myApplicationsTitle: String
    /** Second line of that 프로필 row. */
    val myApplicationsMenuSubtitle: String
    val myApplicationsEmpty: String
    val myApplicationsError: String
    /** The 사역 half, until hanmaum-dn-server#170 gives it anything to show. */
    val myApplicationsServeComingSoon: String

    // 양육 (training list and detail)
    val nurtureTitle: String
    val nurtureEyebrow: String
    /** List tag: the member can apply right now. */
    val nurtureOpen: String
    /** List tag, and the disabled button label when no course is open. */
    val nurtureClosed: String
    /** 상시 접수: shown instead of a registration end date. */
    val nurtureAlwaysOpen: String
    /** 503 COURSE_APPLICATION_UNAVAILABLE, and the title of the cancel dialog. */
    val nurtureUnavailable: String
    val nurtureUnavailableContact: String
    val nurtureEmpty: String
    val nurtureFilterAll: String
    /** The chosen filter matches no course. */
    val nurtureFilterEmpty: String
    /** End of an open registration on the list card. */
    fun nurtureDeadlineOpen(end: String): String
    /** End of a registration that is over. */
    fun nurtureDeadlineClosed(end: String): String
    val nurturePeriod: String
    val nurtureTime: String
    val nurturePlace: String
    val nurtureLeader: String
    val nurtureAudience: String
    val nurtureCourseSelect: String
    val nurtureSelectedCourse: String
    val nurtureApply: String
    val nurtureClosedHint: String
    /** The server says a member may not apply to a course, but not why. */
    val nurtureCourseNotEligible: String
    val nurtureStatusTitle: String
    val nurtureStatusCourse: String
    val nurtureStatusAppliedOn: String
    val nurtureCancel: String
    val nurtureStatusApplied: String
    val nurtureStatusEnrolled: String
    val nurtureStatusInProgress: String
    val nurtureStatusCompleted: String
    val nurtureStatusDropped: String
    val nurtureStatusUnknown: String
    val nurtureCancelConfirmTitle: String
    val nurtureCancelConfirmBody: String
    val nurtureCancelConfirmAction: String
    val nurtureAbortConfirmTitle: String
    val nurtureAbortConfirmBody: String
    val nurtureAbortConfirmAction: String
    val nurtureCancelKeep: String
    val nurtureCancelBusy: String
    val nurtureCancelFailedTitle: String
    val nurtureCancelFailedBody: String
    val nurtureCancelNotAllowedTitle: String
    val nurtureCancelNotAllowedBody: String
    val nurtureCancelGoneTitle: String
    val nurtureCancelGoneBody: String
    /** Registration window; [start] and [end] come from [nurtureMonthDay]. */
    fun nurtureWindow(start: String, end: String): String
    fun nurtureWindowUntil(end: String): String
    fun nurtureWindowFrom(start: String): String
    /** [month] is 1-based. */
    fun nurtureMonthDay(month: Int, day: Int): String
    /** [month] is 1-based. */
    fun nurtureFullDate(year: Int, month: Int, day: Int): String
    fun nurtureStarts(date: String): String
    fun nurtureWeeks(weeks: Int): String
    /** [day] is an entry of [dayHeaders]. */
    fun nurtureWeekly(day: String): String
    fun nurtureMinutes(minutes: Int): String

    // 양육 application form (#174)
    val nurtureFormBasicGroup: String
    val nurtureFormBasicHint: String
    val nurtureFormChurchGroup: String
    val nurtureFormExperienceGroup: String
    val nurtureFormExperienceHint: String
    val nurtureFormRequired: String
    val nurtureFormOptional: String
    /** Placeholder of a choice field with nothing chosen yet. */
    val nurtureFormChoose: String
    val nurtureFormMissingInProfile: String
    val nurtureFormErrorRequired: String
    val nurtureFormErrorEmail: String
    val nurtureFormErrorDate: String
    val nurtureFormErrorPhone: String
    val nurtureFormErrorChoice: String
    val nurtureFormConsent: String
    val nurtureFormConsentBody: String
    val nurtureFormSubmitting: String
    val nurtureFormRetry: String
    /** Disabled button label once the course is full. */
    val nurtureFormFull: String
    /** Disabled button label when the member may not apply. */
    val nurtureFormNotEligible: String
    val nurtureFormSuccessTitle: String
    fun nurtureFormSuccessBody(courseName: String): String
    val nurtureFormKeptInput: String
    val nurtureFormFullTitle: String
    val nurtureFormFullBody: String
    val nurtureFormClosedTitle: String
    val nurtureFormClosedBody: String
    val nurtureFormAlreadyTitle: String
    val nurtureFormAlreadyBody: String
    val nurtureFormNotEligibleTitle: String
    val nurtureFormInvalidTitle: String
    val nurtureFormInvalidBody: String
    val nurtureFormFailedTitle: String
    val nurtureFormFailedBody: String
    // Field labels, used when the external API sends none.
    val nurtureFieldName: String
    val nurtureFieldBirthDate: String
    val nurtureFieldEmail: String
    val nurtureFieldPhone: String
    val nurtureFieldGender: String
    val nurtureFieldBaptized: String
    val nurtureFieldBaptizeType: String
    val nurtureFieldResidence: String
    val nurtureFieldGyogu: String
    val nurtureFieldSoon: String
    val nurtureFieldChildren: String
    val nurtureFieldHistory: String
    val nurtureFieldWaiting: String
    val nurtureFieldRunning: String
    val nurtureFieldComment: String
    val nurtureFieldHistoryPlaceholder: String
    // Labels of the known option sets (legacy application form codes), used when the API sends none.
    val nurtureOptionFemale: String
    val nurtureOptionMale: String
    val nurtureOptionInfantBaptism: String
    val nurtureOptionChildBaptism: String
    val nurtureOptionConfirmation: String
    val nurtureOptionBaptism: String
    val nurtureOptionUnbaptized: String

    // 단기 사역 (#327). Never "섬김의 기회".
    val serveTitle: String
    val serveEmpty: String
    val serveEmptyBody: String
    /** 403 on 단기 사역, like [attendanceCheckInNotAllowed] for the check-in. */
    val serveNotAllowed: String
    val serveNotAllowedBody: String
    val serveLoadFailed: String
    val serveLoadFailedBody: String
    val serveCategoryCleaning: String
    val serveCategoryWorship: String
    val serveCategoryService: String
    val serveCategoryOther: String
    val serveOpenToAll: String
    val serveQualificationRequired: String
    val serveTime: String
    val servePlace: String
    val serveContact: String
    val serveSpots: String
    val serveEligibility: String
    val serveDescription: String
    val serveRegister: String
    val serveRegistering: String
    val serveRegistered: String
    /** The short badge on a list row, not the sentence in the detail. */
    val serveRegisteredBadge: String
    val serveFull: String
    val serveStarted: String
    val serveCancelled: String
    val serveRegisterFailed: String
    val serveRefreshFailed: String
    val serveNotFound: String
    val serveNotFoundBody: String
    val serveCountUnavailable: String
    val serveBackToList: String
    /** Signed up of capacity, e.g. "8/12명". */
    fun serveCount(count: Long, capacity: Int): String
    /** The same count on a list card, set wider. */
    fun serveCardCount(count: Long, capacity: Int): String
    /** [date] from [nurtureMonthDay], [weekday] an entry of [dayHeaders], [time] from [serveTimeOfDay]. */
    fun serveDateTime(date: String, weekday: String, time: String): String

    /** [clock] is a 12-hour "h:mm". */
    fun serveTimeOfDay(isPm: Boolean, clock: String): String
}

object EnStrings : AppStrings {
    override val consentTitle = "Privacy information"
    override val consentLabel = "I consent to processing my personal data for church activities"
    override val consentDetail = "This includes religious information, such as church affiliation and baptism. See the privacy policy for the purposes and scope."
    override val consentPolicy = "Read privacy policy"
    override val consentWithdrawalHint = "You can withdraw your consent. See the privacy policy for details and contact information."
    override val consentMissingTitle = "Please review the privacy information"
    override val consentMissingBody = "There is no consent record for this account. Review the purposes and scope before deciding."
    override val consentOutdatedTitle = "The privacy information has changed"
    override val consentOutdatedBody = "Please read the current version and make a new choice. Your previous selection has been cleared."
    override val consentLoading = "Loading privacy information…"
    override val consentLoadFailed = "The privacy information could not be loaded. Check your connection and try again."
    override val consentSaveFailed = "Your consent has not been saved. Please try again."
    override val consentUnavailable = "The privacy policy is not available yet. Please contact the church team."
    override val consentLinkFailed = "The link could not be opened. Please try again or contact the church team."
    override val consentRetry = "Try again"
    override val consentContinueLabel = "Agree and continue"
    override val consentSaving = "Saving…"
    override val consentGranted = "Privacy consent"
    override fun consentRecord(date: String, version: String): String = "Agreed on $date · Version $version"
    override val consentContact = "Privacy contact"
    override val consentController = "Hanmaum Church"
    override val consentWithdraw = "Withdraw consent"
    override val consentWithdrawTitle = "Withdraw your privacy consent?"
    override val consentWithdrawBody = "You stay signed in, but you cannot use the app until you agree again. This does not affect processing before withdrawal or delete your account."
    override val consentWithdrawFailed = "Consent could not be withdrawn. Please try again."
    override fun consentVersion(version: String): String = "Version $version"
    override fun consentNewVersion(version: String): String = "New version $version"
    override fun consentPreviousVersion(version: String): String = "Previous consent: version $version"
    override fun consentProblem(problem: ConsentProblem): String = when (problem) {
        ConsentProblem.LOAD -> consentLoadFailed
        ConsentProblem.SAVE -> consentSaveFailed
        ConsentProblem.VERSION_OUTDATED -> consentOutdatedBody
        ConsentProblem.REQUIRED -> consentMissingBody
        ConsentProblem.POLICY_UNAVAILABLE -> consentUnavailable
        ConsentProblem.WITHDRAW -> consentWithdrawFailed
    }
    override val homeMainHall = "Main sanctuary"
    override fun servicePart(number: Int) = "Service $number"
    override val navMenu = "Menu"
    override val menuTitle = "Full menu"
    override val menuWorship = "Worship and Scripture"
    override val menuCommunity = "Community"
    override val menuMore = "More"
    override val menuAttendance = "Attendance"
    override val homePinned = "Pinned announcements"
    override val homeAllNews = "All news"
    override val homeBulletin = "View bulletin"
    override val homeSchedule = "View service schedule"
    override val attendanceSlideToCheckIn = "Slide to check in"
    override val fullWeekdays = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
    override fun calendarDayEvents(day: Int) = "Events on day $day"
    override fun calendarEventCount(count: Int) = "$count ${if (count == 1) "event" else "events"}"
    override val appBrand = "Hanmaum DN"
    override val splashTagline = "A community growing in faith together"
    override val loginWelcome = "Welcome back"
    override val loginSubtitle = "Sign in with your $appBrand account"
    override fun appVersion(version: String) = "Version $version"
    override fun currentAppVersion(version: String) = "Current version: v$version"
    override val loginCheckingProfile = "Checking your account…"
    override val loginAgain = "Please sign in again."
    override val loginFailedTitle = "Couldn't sign you in"
    override val loginBusy = "Signing in…"
    override val loginWithAccount = "Sign in with your account"
    override val loginNoAccount = "Don't have an account yet?"
    override val newsAll = "All"
    override val categoryNotice = "Notice"
    override val categoryReleaseNote = "Release Notes"
    override val categoryEvent = "Event"
    override val labelWhen = "When"
    override val churchOffice = "Church office"
    override val authorAdmin = "Administrator"
    override val imageDescription = "Image"
    override val announcementImageUnavailable = "Image could not be loaded"
    override val nextService = "Next service"
    override val nothingScheduled = "Not scheduled"
    override val attendanceThisMonth = "Attendance this month"
    override val communityTitle = "Community"
    override val communityBody = "We're preparing a place to share news and prayer requests with each other."
    override val communityNotify = "Notify me when it opens"
    override val rsvpNeedsAnswer = "Response needed"
    override val rsvpByDeadline = "By deadline"
    override val rsvpAnswered = "Answered"
    override val rsvpCanChange = "You can change your answer"
    override val rsvpNotGoing = "Not attending"
    override val rsvpMaybe = "Undecided"
    override val rsvpGoingNote = "I'll be attending"
    override val rsvpNotGoingNote = "I can't attend this time"
    override val rsvpMaybeNote = "I haven't decided yet"
    override val rsvpReminderWeek = "Another reminder one week before the deadline"
    override val rsvpEmpty = "No upcoming events"
    override val rsvpEmptyBody = "Events that need your response will appear here"
    override val rsvpClosedTitle = "You can't respond to this event right now"
    override val rsvpClosedBody = "The response window is not open, or the event was withdrawn."
    override val rsvpUnreadable = "This event could not be loaded."
    override val profileEdit = "Edit profile"
    override val profileEditSubtitle = "Change photo and personal details"
    override val profileFaithSubtitle = "Attendance · Quiet time · Memorization"
    override val attendanceThisYear = "Attendance this year"
    override val profileMinistries = "My ministries"
    override val profileChangePhoto = "Change photo"
    override val profilePhoto = "Profile photo"
    override val profilePhotoNone = "No profile photo"
    override val profileCropTitle = "Adjust photo"
    override val profileCropHint = "Pinch to zoom and drag to reposition."
    override val profileCropDone = "Done"
    override val profilePhotoTooSmall = "Choose a photo at least 200 pixels wide and tall."
    override val profilePhotoChoose = "Choose photo"
    override val profilePhotoChooseOther = "Choose another photo"
    override val profilePhotoRemove = "Remove photo"
    override val profilePhotoSavesItself = "The photo is uploaded privately. Tap Done to save the crop."
    override val profilePhotoUnsaved = "Not saved yet"
    override val profilePhotoPreparing = "Preparing photo…"
    override val profilePhotoUploadingIndeterminate = "Uploading…"
    override val profilePhotoProcessing = "Saving on the server…"
    override val profilePhotoDeleting = "Removing photo…"
    override val profilePhotoChecking = "Checking whether the photo was saved…"
    override val profilePhotoUncertain = "We could not confirm whether the new photo was saved. Check again once you are online."
    override val profilePhotoRecheck = "Check again"
    override val profileMissing = "No profile was found for this account."
    override val profilePhotoOffline = "You are offline. The photo can be changed once you are connected."
    override val profilePhotoDeleteTitle = "Remove profile photo?"
    override val profilePhotoDeleteBody = "Your initials will be shown instead, on all your devices."
    override val profilePhotoDeleteConfirm = "Remove"
    override val profilePhotoErrorTooLarge = "This photo is too large (max. 5 MB). Please choose another one."
    override val profilePhotoErrorUnsupported = "This file type is not supported. Please choose a JPEG, PNG or HEIC photo."
    override val profilePhotoErrorInvalid = "This photo could not be read. Please choose another one."
    override val profilePhotoErrorStorage = "The photo storage is not reachable right now. Your current photo stays."
    override val profilePhotoErrorNetwork = "No connection. Your current photo stays."
    override val profilePhotoErrorAuth = "Your session has expired. Please sign in again."
    override val profilePhotoErrorDenied = "You cannot change the photo right now."
    override val profilePhotoErrorUnavailable = "Your profile is not available right now."
    override val profilePhotoErrorUnreadable = "The selected photo could not be loaded. Please choose another one."
    override val profilePhotoErrorUnknown = "The photo could not be saved. Your current photo stays."
    override fun profilePhotoUploading(percent: Int) = "Uploading… $percent%"
    override val profileEditable = "Information you can edit"
    override val profileChurchManaged = "Information managed by the church"
    override val profileContactPrefix = "To request a change, contact\n"
    override val profileContactSuffix = "."
    override val calendarMonthView = "Month"
    override val attendanceYear = "This year"
    override val attendanceRate = "Attendance rate"
    override val attendanceRecent = "Recent attendance"
    override val hidePassword = "Hide password"
    override val showPassword = "Show password"

    override val initialLanguageHint = "Choose the language for the app. You can change it later in Settings."
    override val registerKoreanNameHint = "Please enter your Korean family name and given name in Hangul, if possible."
    override val registerLastNameExample = "e.g. 홍"
    override val registerFirstNameExample = "e.g. 길동"
    override val bulletin = EnBulletinStrings
    override val languageTag = "en"
    override val loginBrowserHelp get() = "Enter your email and password in the secure sign-in window. Use ‘$loginForgotPassword’ there to reset your password."
    override val retry = "Retry"
    override val back = "Back"
    override val save = "Save"
    override val cancel = "Cancel"
    override val confirm = "Confirm"
    override val saving = "Saving…"
    override val errorOccurred = "An error occurred"
    override val settingsGroupDisplay = "Display"
    override val settingsGroupSignIn = "Sign-in"
    override val settingsGroupPrivacy = "Privacy"
    override val settingsGroupNotifications = "Notifications"
    override val settingsPushDesc = "Announcements, events and attendance reminders"
    override val settingsThemeSubtitle = "Choose how the app looks"
    override val settingsLocationDenied = "Allow location access in system settings"
    override val settingsDeleteAccount = "Delete account"
    override val deleteAccountTitle = "Delete your account?"
    override val deleteAccountBody = "You will be signed out right away and can no longer use the app.\n\nYour sign-in, profile, photo and entry in the member list will be permanently deleted after 30 days. Attendance is kept only without your name.\n\nIf you change your mind within these 30 days, please contact the church team."
    override val deleteAccountContinue = "Continue"
    override val deleteAccountConfirmTitle = "Really delete your account?"
    override val deleteAccountConfirmBody = "You cannot undo this yourself in the app."
    override val deleteAccountConfirm = "Delete account"
    override val deleteAccountDeleting = "Deleting…"
    override val deleteAccountUnconfirmed = "The deletion could not be confirmed. Check your connection and try again."
    override val deleteAccountRefused = "Your account was not deleted. Please try again later."
    override val errorTitle = "Something went wrong"
    override val errorBody = "The page could not be loaded. Check your connection and try again."
    override val errorRetry = "Try again"
    override val errorGoHome = "Go to home"
    override val errorRequired = "This field is required"
    override val errorInvalidEmail = "Please enter a valid email address"
    override val errorPasswordRequirements = "Password doesn't meet the requirements"
    override val errorDateIncomplete = "Please enter the full date (YYYY.MM.DD)"
    override val errorDateInvalid = "Invalid date"
    override val errorInvalidPostcode = "Enter a valid postcode (5 digits)"
    override val errorInvalidCity = "Enter a valid city"
    override val errorInvalidHouseNumber = "Enter a valid house number (e.g. 5, 12a)"
    override val registerEmailAlreadyRegistered = "This email is already registered. Sign in or use a different email address."
    override val registerFailed = "Registration failed. Please try again."
    override val registerSuccessLogin = "Registration successful. Please log in."
    // Notice carried to the login screen after registering (#168)
    override val noticeRegisteredTitle = "Your application was sent"
    override val noticeVerifyEmailBody = "Confirm the email we sent you, then sign in."
    override val noticeRegisteredBody = "Please sign in."
    override val noticeAccountDeletedTitle = "Account deleted"
    override val noticeAccountDeletedBody = "You have been signed out. Your data will be permanently deleted after 30 days."
    // Attendance history list (#110)
    override val attendancePresent = "Attended"
    override val attendanceAbsent = "Missed"
    override val attendanceNoRecords = "No attendance recorded yet"
    // 행사 참석 entry on 출석 현황 (#163)
    override val rsvpPendingCount = "{n} events awaiting your reply"
    override val rsvpAllAnswered = "You have replied to every event"
    override val rsvpPendingHint = "Let them know whether you are coming"
    override val rsvpAllAnsweredHint = "Tap to review your replies"
    // Attendance history calendar (#164)
    override val attendanceHistoryTitle = "Attendance record"
    override val attendanceViewAll = "View all"
    override val attendanceDayServices = "Services on {month} {day}"
    override val attendanceCount = "{n}"
    override val attendanceNoneThisDay = "No attendance on this day"
    override val attendanceLoadFailed = "Could not load your attendance record"
    override val attendanceCheckInNotAllowed = "Your account cannot check in right now. Please contact your group leader or an admin."
    override val attendanceRetry = "Retry"
    override val attendanceCheckedInAt = "Attended at {time}"
    // Register form — chrome, field labels and the password checklist
    override val registerTitle = "Sign up"
    override val registerHeadline = "Let's begin together"
    override val registerSubtitle = "After you apply, a leader reviews your request before you can use the app."
    override val registerRequiredLegend = "* marks a required field"
    override val registerMissingRequired = "Please fill in every required field"
    override val registerUnavailableTitle = "Registration isn't possible right now"
    override val registerUnavailableBody = "Something went wrong and your registration couldn't be completed. Please try again later."
    override val registerUnavailableContactPrefix = "If the problem persists, please contact "
    override val registerUnavailableTeam = "the DN Youth dev team"
    override val registerUnavailableContactSuffix = "."
    override val registerSubmit = "Apply"
    override val registerSubmitting = "Submitting…"
    override val fieldLastName = "Last name"
    override val fieldFirstName = "First name"
    override val fieldEmail = "Email"
    override val fieldPhone = "Phone"
    override val phoneCountryPickerTitle = "Country code"
    override fun phoneCountryPickerPreselected(country: String) = "Preselected from your device region · $country"
    override val phoneCountrySearchPlaceholder = "Search country or code"
    override val phoneCountryFrequent = "FREQUENTLY USED"
    override val phoneCountryAll = "ALL COUNTRIES · A–Z"
    override val phoneCountryTapToApply = "Tap to apply"
    override val fieldPassword = "Password"
    override val fieldBirthDate = "Date of birth"
    override val fieldIdentityStatus = "Status"
    override val identityStatusPlaceholder = "Select"
    override val identityStatusPickerTitle = "Select status"
    override val identityStatusPickerHint = "Pick the one closest to your current situation"
    override val identityEmployee = "Employee"
    override val identityUniversityStudent = "University / graduate student"
    override val identityExamPreparation = "Exam preparation"
    override val identityWorkingHoliday = "Working holiday"
    override val identityExchangeStudent = "Exchange student"
    override val identitySelfEmployed = "Self-employed"
    override val identityExpatriate = "Expatriate"
    override val identityJobSeeking = "Job seeking"
    override val fieldWorkOrSchool = "Affiliation"
    override val workOrSchoolPlaceholder = "School / employer"
    override val fieldStreet = "Street"
    override val fieldHouseNumber = "No."
    override val fieldZipCode = "Postcode"
    override val fieldCity = "City"
    override val passwordRuleLength = "At least 8 characters"
    override val passwordRuleCase = "Upper and lower case"
    override val passwordRuleDigit = "A digit"
    override val passwordRuleSpecial = "A special character"
    override val passwordRuleNotEmail = "Different from your email"
    override val laterButton = "Later"
    override val allowPermission = "Allow"
    override val navHome = "Home"
    override val navNews = "News"
    override val navCalendar = "Calendar"
    override val navAlbum = "Album"
    override val navProfile = "Profile"
    override val navAttendance = "Attendance"
    override val notifications = "Notifications"
    override val unreadNotifications = "Unread notifications"
    override val notificationsTitle = "Notifications"
    override val backToNotifications = "Back to notifications"
    override val notificationsEmpty = "You'll see notifications here when they arrive"
    override val notificationsReadAll = "Mark all read"
    override val notificationsDeleteAll = "Delete all"
    override val notificationsDelete = "Delete"
    override val moreOptions = "More options"
    override val notificationsToday = "Today"
    override val notificationsYesterday = "Yesterday"
    override val notificationsEarlier = "Earlier"
    override val notificationsError = "Couldn't load notifications"
    override val notificationTimeJustNow = "just now"
    override fun notificationTimeMinutesAgo(minutes: Int) = "${minutes}m ago"
    override fun notificationTimeHoursAgo(hours: Int) = "${hours}h ago"
    override fun notificationTimeDaysAgo(days: Int) = "${days}d ago"
    override val checkInReminder = "Are you at church? Please don't forget to check in 🙏 Thank you!"
    override val attendanceChannelName = "Attendance"
    override val attendanceChannelDescription = "Check-in reminder when you arrive at church"
    override val announcementChannelName = "Announcements"
    override val pushPrimingTitle = "Don't miss new announcements"
    override val pushPrimingBody = "We'll notify you when something new is posted"
    override val pushPrimingEnable = "Turn on notifications"
    override val settingsPushToggle = "Push notifications"
    override val settingsPushPermissionOffTitle = "Notifications are off"
    override val settingsPushOpenSystemSettings = "Open phone settings"
    override val settingsPushSaveFailed = "Couldn't save. Please try again."
    override val profileLogout = "Logout"
    override val profileTimeTogether = "Time together"
    override val profileQtRecord = "Quiet time"
    override val profileMemorizationRecord = "Memory verses"
    override fun profileTimeTogetherValue(years: Int, months: Int) = when {
        years > 0 && months > 0 -> "${years}y ${months}m"
        years > 0 -> "${years}y"
        months > 0 -> "${months}m"
        else -> "New"
    }
    override val profileLanguage = "LANGUAGE"
    override val selectLanguage = "Select Language"
    override val profileTheme = "THEME"
    override val selectTheme = "Select Theme"
    override val themeSystem = "System"
    override val themeLight = "Light"
    override val themeDark = "Dark"
    override val profileAppLock = "App Lock (Face ID / Touch ID)"
    override val appLockUnavailable = "No biometrics enrolled on this device"
    override val lockTitle = "Locked"
    override val lockSubtitle = "Unlock DN App to continue"
    override val lockUnlockButton = "Unlock"
    override val lockUsePassword = "Use password instead"
    override val profileFaceIdLogin = "Face ID Sign-In"
    override val faceIdLoginDesc = "Use Face ID / Touch ID to sign in automatically"
    override val faceIdDenied = "Allow Face ID for this app in the iPhone Settings"
    override val biometricsUnavailableNow = "Biometrics are not available right now"
    override val faceIdSetupTitle = "Confirm your password"
    override val faceIdSetupSubtitle = "Enter it once so Face ID can sign you in from now on."
    override val loginForgotPassword = "Forgot your password?"
    override val loginUseFaceId = "Enable Face ID sign-in"
    override val loginSignInWithFaceId = "Sign in with Face ID"
    override val profileKeepSignedIn = "Keep me signed in"
    override val keepSignedInDesc = "Stay signed in between app launches"
    override val profileLocationSharing = "Location Sharing"
    override val arrivalReminder = "Church arrival reminder"
    override val arrivalNeedsLocation = "First turn on location sharing and allow precise location."
    override val arrivalDescription = "Remind me to check in when I arrive for worship. Notifications must be enabled."
    override val arrivalDenied = "In Android settings, allow precise location all the time, then turn on the reminder again."
    override val arrivalDisclosure = "Hanmaum Church DN uses your precise location in the background, even when the app is closed or not in use, to remind you to check in when you arrive at church for worship. Your phone detects arrival locally. This does not check you in automatically. Where prompted, choose Allow all the time under Permissions → Location. You can decline and still check in manually."
    override val locationSharingDesc = "Your location is sent with each attendance check-in"
    override val sectionThisMonth = "THIS MONTH"
    override val sectionLastMonth = "LAST MONTH"
    override val sectionEarlier = "EARLIER"
    override val announcementUnavailableTitle = "This announcement is no longer available"
    override val announcementUnavailableBody = "It may have expired or been removed."
    override val announcementUnavailableAction = "See all announcements"
    override val labelEmail = "EMAIL ADDRESS"
    override val labelPhone = "PHONE NUMBER"
    override val labelStreet = "STREET"
    override val labelHouseNumber = "HOUSE NO."
    override val labelZipCode = "ZIP CODE"
    override val labelCity = "CITY"
    override val ministryListTitle = "Ministries"
    override val ministryListSubtitle = "Discover the ministries serving our church"
    override val ministryListEmpty = "No ministries yet"
    override val aboutMinistriesBody = "Meet the teams\nyou can serve with."
    override val aboutPastorsTitle = "Our pastors"
    override val aboutPastorsBody = "Soon you can meet the pastors\nserving our church."
    override val aboutComingSoon = "Coming soon"
    override val newsFeatured = "FEATURED"
    override val newsReadFull = "READ FULL STORY →"
    override val newsDetails = "DETAILS →"
    override val newsEmpty = "No news yet"
    override val churchName = "한마음 교회"
    override val share = "Share"
    override val albumPhotoCount = "{n} photos"
    override val attendanceServiceDayOnly = "Check-in is only available on a service day"
    override val attendanceWindow = "Check-in window: {start} – {end}"
    override val attendanceCheckIn = "Check in"
    override val attendanceNotInWindow = "Outside check-in hours"
    override val ministryApplyUnavailable = "Coming soon."
    override val ministryApplyUnavailableContact = "Please contact the person in charge."
    override val ministryAbout = "About"
    override val ministryRequirements = "Requirements"
    override val ministrySchedule = "Schedule"
    override val ministryContact = "Contact"
    override fun ministryLeaderName(name: String) = "Led by $name"
    override val ministryNoLeader = "No leader yet"
    override val ministryFactLeader = "Leader"
    override val ministryMeetingTime = "Meeting time"
    override val ministryPlace = "Place"
    override val ministryDetailTitle = "Ministry"
    override val ministryDetailEyebrow = "Serving together"
    override val ministryFactStatus = "Status"
    override val ministryRecruiting = "Open"
    override val ministryRecruitingClosed = "Closed"
    override val ministryHeartTitle = "Our heart"
    override val ministryApply = "Apply"
    override fun ministryMemberCount(count: Int) = if (count == 1) "1 member" else "$count members"
    override val profileEmailUnverified = "Not verified"
    override val checkStatus = "Check Status"
    override val albumEmpty = "No photos yet"
    override val albumsEmpty = "No albums"
    override val comingSoon = "Coming soon"
    override val list = "List"
    override val months = listOf("", "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December")
    override val yearSuffix = ""
    override val pendingTitle = "Pending Approval"
    override val rejectedTitle = "Registration Not Approved"
    override val rejectedBody = "You are not registered as part of the $appBrand congregation.\nPlease contact us at the address below."
    override val rejectedContactLabel = "Contact"
    override val pendingBody = "Your registration has been submitted. An admin will review your application soon."
    override val calendarPrevMonth = "Previous month"
    override val calendarNextMonth = "Next month"
    override val calendarEventsThisMonth = "Events this month"
    override val calendarNoEvents = "No events"
    override val calendarNoEventsThisDay = "No events on this day"
    override val calendarAllDay = "All day"
    override val calendarLoadFailed = "The calendar could not be loaded."
    override val dayHeaders = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    override val attendanceNoService = "No service today"
    override val attendanceCheckedIn = "Checked in!"
    override val attendanceReady = "Ready to check in"
    override val attendanceLocation = "Location"
    override val floorPlanTitle = "Church Map"
    override val stairs = "Stairs"
    override val mapView = "Map"
    override val findRoom = "Find a room"
    override val closeRoom = "Close room details"
    override val rsvpSheetTitle = "Events"
    override val rsvpMultiHeader = "Events to attend"
    override val rsvpAttend = "Attend"
    override val rsvpAttendShort = "Attend"
    override val rsvpLater = "Later"
    override val rsvpDone = "Attending"
    override val rsvpAnnouncementCta = "RSVP to this event"
    private val rsvpWeekdays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    override fun rsvpDate(date: LocalDate, includeWeekday: Boolean): String {
        val value = "${months[date.month.ordinal + 1].take(3)} ${date.day}"
        return if (includeWeekday) "${rsvpWeekdays[date.dayOfWeek.ordinal]}, $value" else value
    }
    override fun rsvpDeadline(date: String) = "Reply by $date"
    override fun rsvpRespondedOn(date: String) = "Replied on $date"
    override fun rsvpReminderHint(date: String) = "Undecided · One more reminder on $date"
    override fun rsvpSheetDeadline(date: String) = "Please reply by $date · We need to confirm the headcount"
    override val settingsTitle = "Settings"
    override val personalInfoTitle = "Personal Info"
    override val labelBirthDate = "BIRTH DATE"
    override val labelDivision = "DIVISION"
    override val labelGroup = "GROUP"
    override val labelName = "NAME"
    override val lockedFieldHint = "Managed by the church office"
    override val profileSaved = "Saved"
    override val selectDate = "Select date"
    override val markRecitation = "Complete today’s verse recitation"
    override val markQuietTime = "Complete today’s quiet time"
    override val verseTodayTitle = "Quiet time"
    override val verseReadAction = "Read"
    override val verseWeeklyTitle = "Memory verse"
    override val verseSundayServiceTitle = "Sunday service"
    override val verseSundayServiceHint = "Read along with today’s sermon passage"
    override fun verseRecordsUnavailable(reason: String) = "Could not load your record. Please try again."
    override fun verseStreakRatio(marked: Int, total: Int) = "$marked/$total days"
    override fun verseRecordDaysValue(days: Long) = "$days"
    override val verseWeeklyEmpty = "No memory verse has been published yet"
    override val verseWeeklyUnavailable = "Could not load the memory verse"
    override fun verseWeeklyRemembered(reference: String) = "Last verse · $reference"
    override fun verseWeekRange(startMonth: Int, startDay: Int, endMonth: Int, endDay: Int) =
        "${months[startMonth].take(3)} $startDay – ${months[endMonth].take(3)} $endDay"

    override val faithLife = faithEn
    override val faithLifeTitle = "My faith life"
    override val myApplicationsTitle = "My applications"
    override val myApplicationsMenuSubtitle = "Track your training and ministry applications"
    override val myApplicationsEmpty = "You have not applied for anything yet."
    override val myApplicationsError = "Your applications could not be loaded."
    override val myApplicationsServeComingSoon = "Coming soon."

    override val nurtureTitle = "Training"
    override val nurtureEyebrow = "Growing in the Word"
    override val nurtureOpen = "Open"
    override val nurtureClosed = "Closed"
    override val nurtureAlwaysOpen = "Open all year"
    override val nurtureUnavailable = "Coming soon."
    override val nurtureUnavailableContact = "Please contact the person in charge."
    override val nurtureEmpty = "No courses are open for application right now."
    override val nurtureFilterAll = "All"
    override val nurtureFilterEmpty = "No courses here right now."
    override fun nurtureDeadlineOpen(end: String) = "Until $end"
    override fun nurtureDeadlineClosed(end: String) = "Closed $end"
    override val nurturePeriod = "Period"
    override val nurtureTime = "Time"
    override val nurturePlace = "Place"
    override val nurtureLeader = "Led by"
    override val nurtureAudience = "Recommended for"
    override val nurtureCourseSelect = "Choose a class"
    override val nurtureSelectedCourse = "Class"
    override val nurtureApply = "Apply"
    override val nurtureClosedHint = "Applications are closed. Please wait for the next intake."
    override val nurtureCourseNotEligible = "You cannot apply to this class"
    override val nurtureStatusTitle = "Your application"
    override val nurtureStatusCourse = "Class"
    override val nurtureStatusAppliedOn = "Applied on"
    override val nurtureCancel = "Cancel application"
    override val nurtureStatusApplied = "Applied"
    override val nurtureStatusEnrolled = "Confirmed"
    override val nurtureStatusInProgress = "In progress"
    override val nurtureStatusCompleted = "Completed"
    override val nurtureStatusDropped = "Cancelled"
    override val nurtureStatusUnknown = "Checking"
    override val nurtureCancelConfirmTitle = "Cancel this application?"
    override val nurtureCancelConfirmBody = "Your place is freed. Taking part later needs a new application."
    override val nurtureCancelConfirmAction = "Cancel application"
    override val nurtureAbortConfirmTitle = "Stop this training?"
    override val nurtureAbortConfirmBody =
        "Stopping means it will not count as completed. Taking part later needs a new application."
    override val nurtureAbortConfirmAction = "Stop training"
    override val nurtureCancelKeep = "Close"
    override val nurtureCancelBusy = "Cancelling…"
    override val nurtureCancelFailedTitle = "Could not cancel."
    override val nurtureCancelFailedBody = "Your application is unchanged. Please try again in a moment."
    override val nurtureCancelNotAllowedTitle = "You already completed this training."
    override val nurtureCancelNotAllowedBody =
        "A completed training cannot be cancelled. Please contact the person in charge."
    override val nurtureCancelGoneTitle = "No application found."
    override val nurtureCancelGoneBody =
        "It looks already cancelled, or handled by the office. Loading the latest state."
    override fun nurtureWindow(start: String, end: String) = "Apply $start – $end"
    override fun nurtureWindowUntil(end: String) = "Apply by $end"
    override fun nurtureWindowFrom(start: String) = "Apply from $start"
    override fun nurtureMonthDay(month: Int, day: Int) = "$month/$day"
    override fun nurtureFullDate(year: Int, month: Int, day: Int) = "$month/$day/$year"
    override fun nurtureStarts(date: String) = "Starts $date"
    override fun nurtureWeeks(weeks: Int) = if (weeks == 1) "1 week" else "$weeks weeks"
    override fun nurtureWeekly(day: String) = "Every $day"
    override fun nurtureMinutes(minutes: Int) = "$minutes min"

    override val nurtureFormBasicGroup = "Basic information"
    override val nurtureFormBasicHint = "Name and date of birth come from your profile and cannot be changed here. Everything else is used for this application only."
    override val nurtureFormChurchGroup = "Church information"
    override val nurtureFormExperienceGroup = "Training experience"
    override val nurtureFormExperienceHint = "Only fill in what applies to you."
    override val nurtureFormRequired = "Required"
    override val nurtureFormOptional = "Optional"
    override val nurtureFormChoose = "Please choose"
    override val nurtureFormMissingInProfile = "Your profile has no value for this. Please enter it here."
    override val nurtureFormErrorRequired = "This field is required."
    override val nurtureFormErrorEmail = "Please enter a valid email address."
    override val nurtureFormErrorDate = "This date does not exist."
    override val nurtureFormErrorPhone = "Please enter a phone number made of digits."
    override val nurtureFormErrorChoice = "Please choose one of the options."
    override val nurtureFormConsent = "I agree to the collection and use of my personal data"
    override val nurtureFormConsentBody = "Your details are passed to the church's training team to process the application."
    override val nurtureFormSubmitting = "Applying…"
    override val nurtureFormRetry = "Apply again"
    override val nurtureFormFull = "Class full"
    override val nurtureFormNotEligible = "Not available"
    override val nurtureFormSuccessTitle = "Application received"
    override fun nurtureFormSuccessBody(courseName: String) = "$courseName · The team will contact you."
    override val nurtureFormKeptInput = "Your input has been kept."
    override val nurtureFormFullTitle = "This class is full."
    override val nurtureFormFullBody = "If another class is open, please choose it instead."
    override val nurtureFormClosedTitle = "Applications have closed."
    override val nurtureFormClosedBody = "Please apply again at the next intake."
    override val nurtureFormAlreadyTitle = "You have already applied."
    override val nurtureFormAlreadyBody = "You can follow its status under Your application."
    override val nurtureFormNotEligibleTitle = "You cannot apply to this class."
    override val nurtureFormInvalidTitle = "Please check your input."
    override val nurtureFormInvalidBody = "Correct the marked fields and apply again."
    override val nurtureFormFailedTitle = "Could not send your application."
    override val nurtureFormFailedBody = "Please try again in a moment."
    override val nurtureFieldName = "Name"
    override val nurtureFieldBirthDate = "Date of birth"
    override val nurtureFieldEmail = "Email"
    override val nurtureFieldPhone = "Mobile"
    override val nurtureFieldGender = "Gender"
    override val nurtureFieldBaptized = "Baptism"
    override val nurtureFieldBaptizeType = "Type of baptism"
    override val nurtureFieldResidence = "Place of residence"
    override val nurtureFieldGyogu = "Parish"
    override val nurtureFieldSoon = "Cell group"
    override val nurtureFieldChildren = "Family"
    override val nurtureFieldHistory = "Previous training"
    override val nurtureFieldWaiting = "Pending applications"
    override val nurtureFieldRunning = "Current training"
    override val nurtureFieldComment = "Anything else"
    override val nurtureFieldHistoryPlaceholder = "e.g. QT basic seminar / May 2017 / Hanmaum Church"
    override val nurtureOptionFemale = "Female"
    override val nurtureOptionMale = "Male"
    override val nurtureOptionInfantBaptism = "Infant baptism"
    override val nurtureOptionChildBaptism = "Child baptism"
    override val nurtureOptionConfirmation = "Confirmation"
    override val nurtureOptionBaptism = "Baptism"
    override val nurtureOptionUnbaptized = "Not baptized"
    override val serveTitle = "Short-term serving"
    override val serveEmpty = "No upcoming short-term serving"
    override val serveEmptyBody = "New opportunities will show up here."
    override val serveNotAllowed = "Not available"
    override val serveNotAllowedBody = "This account is not allowed to see short-term serving."
    override val serveLoadFailed = "Couldn't load this"
    override val serveLoadFailedBody = "Check your connection and try again."
    override val serveCategoryCleaning = "Cleaning"
    override val serveCategoryWorship = "Worship"
    override val serveCategoryService = "Service"
    override val serveCategoryOther = "Other"
    override val serveOpenToAll = "Anyone can join."
    override val serveQualificationRequired = "Qualification needed"
    override val serveTime = "When"
    override val servePlace = "Where"
    override val serveContact = "Contact"
    override val serveSpots = "Signed up"
    override val serveEligibility = "Who can join"
    override val serveDescription = "Information"
    override val serveRegister = "Sign up"
    override val serveRegistering = "Signing up…"
    override val serveRegistered = "You're signed up"
    override val serveRegisteredBadge = "Signed up"
    override val serveFull = "Full"
    override val serveStarted = "Already started"
    override val serveCancelled = "Cancelled"
    override val serveRegisterFailed = "We couldn't sign you up. Please check your connection."
    override val serveRefreshFailed = "Couldn't load the latest information."
    override val serveNotFound = "Not found"
    override val serveNotFoundBody = "This short-term serving was deleted or is no longer visible."
    override val serveCountUnavailable = "Unavailable"
    override val serveBackToList = "Back to list"
    override fun serveCount(count: Long, capacity: Int) = "$count/$capacity"
    override fun serveCardCount(count: Long, capacity: Int) = "$count / $capacity"
    override fun serveDateTime(date: String, weekday: String, time: String) = "$weekday, $date · $time"
    override fun serveTimeOfDay(isPm: Boolean, clock: String) = if (isPm) "$clock PM" else "$clock AM"
}

object KoStrings : AppStrings {
    override val consentTitle = "개인정보 처리 안내"
    override val consentLabel = "교회 활동을 위한 개인정보 처리에 동의합니다"
    override val consentDetail = "교회 소속·세례 등 종교 관련 정보가 포함됩니다. 목적과 범위는 개인정보 처리방침에서 확인해 주세요."
    override val consentPolicy = "개인정보 처리방침 보기"
    override val consentWithdrawalHint = "동의는 철회할 수 있습니다. 자세한 내용과 연락처는 처리방침을 확인해 주세요."
    override val consentMissingTitle = "개인정보 처리 내용을 확인해 주세요"
    override val consentMissingBody = "이 계정에 동의 기록이 없습니다. 처리 목적과 범위를 먼저 확인해 주세요."
    override val consentOutdatedTitle = "개인정보 처리 안내가 변경되었습니다"
    override val consentOutdatedBody = "최신 안내를 읽고 다시 선택해 주세요. 이전 선택은 해제되었습니다."
    override val consentLoading = "안내를 불러오는 중…"
    override val consentLoadFailed = "안내를 불러오지 못했습니다. 인터넷 연결을 확인하고 다시 시도해 주세요."
    override val consentSaveFailed = "동의를 저장하지 못했습니다. 아직 저장되지 않았습니다. 다시 시도해 주세요."
    override val consentUnavailable = "개인정보 처리방침이 아직 준비되지 않았습니다. 교회 담당자에게 문의해 주세요."
    override val consentLinkFailed = "링크를 열지 못했습니다. 다시 시도하거나 교회 담당자에게 문의해 주세요."
    override val consentRetry = "다시 시도하기"
    override val consentContinueLabel = "동의하고 계속하기"
    override val consentSaving = "저장 중…"
    override val consentGranted = "개인정보 처리 동의"
    override fun consentRecord(date: String, version: String): String = "동의일 $date · 버전 $version"
    override val consentContact = "개인정보 문의"
    override val consentController = "한마음교회"
    override val consentWithdraw = "동의 철회"
    override val consentWithdrawTitle = "개인정보 처리 동의를 철회할까요?"
    override val consentWithdrawBody = "로그인은 유지되지만 다시 동의할 때까지 앱을 사용할 수 없습니다. 철회 전 처리에는 영향이 없으며 계정이 삭제되지는 않습니다."
    override val consentWithdrawFailed = "동의를 철회하지 못했습니다. 다시 시도해 주세요."
    override fun consentVersion(version: String): String = "버전 $version"
    override fun consentNewVersion(version: String): String = "새 버전 $version"
    override fun consentPreviousVersion(version: String): String = "이전 동의: 버전 $version"
    override fun consentProblem(problem: ConsentProblem): String = when (problem) {
        ConsentProblem.LOAD -> consentLoadFailed
        ConsentProblem.SAVE -> consentSaveFailed
        ConsentProblem.VERSION_OUTDATED -> consentOutdatedBody
        ConsentProblem.REQUIRED -> consentMissingBody
        ConsentProblem.POLICY_UNAVAILABLE -> consentUnavailable
        ConsentProblem.WITHDRAW -> consentWithdrawFailed
    }
    override val homeMainHall = "본당"
    override fun servicePart(number: Int) = "${number}부"
    override val navMenu = "메뉴"
    override val menuTitle = "전체 메뉴"
    override val menuWorship = "예배와 말씀"
    override val menuCommunity = "공동체"
    override val menuMore = "더보기"
    override val menuAttendance = "출석 현황"
    override val menuApplications = "신청 확인"
    override val homePinned = "고정 공지"
    override val homeAllNews = "전체 소식"
    override val homeBulletin = "주보 보기"
    override val homeSchedule = "예배 일정 보기"
    override val attendanceSlideToCheckIn = "밀어서 출석하기"
    override val fullWeekdays = listOf("일요일", "월요일", "화요일", "수요일", "목요일", "금요일", "토요일")
    override fun calendarDayEvents(day: Int) = "${day}일 일정"
    override fun calendarEventCount(count: Int) = "${count}개"
    override val appBrand = "한마음 DN"
    override val splashTagline = "함께 걷는 신앙 공동체"
    override val loginWelcome = "다시 만나서 반가워요"
    override val loginSubtitle = "$appBrand 계정으로 로그인하세요"
    override fun appVersion(version: String) = "버전 $version"
    override fun currentAppVersion(version: String) = "현재 버전: v$version"
    override val loginCheckingProfile = "사용자 정보를 확인하고 있어요."
    override val loginAgain = "다시 로그인해 주세요."
    override val loginFailedTitle = "로그인을 완료하지 못했어요."
    override val loginBusy = "로그인 중…"
    override val loginWithAccount = "계정으로 로그인"
    override val loginNoAccount = "아직 계정이 없으신가요?"
    override val newsAll = "전체"
    override val categoryNotice = "공지"
    override val categoryReleaseNote = "릴리스 노트"
    override val categoryEvent = "행사"
    override val labelWhen = "일시"
    override val churchOffice = "교회 사무실"
    override val authorAdmin = "관리자"
    override val imageDescription = "이미지"
    override val announcementImageUnavailable = "이미지를 불러올 수 없음"
    override val nextService = "다음 예배"
    override val nothingScheduled = "예정 없음"
    override val attendanceThisMonth = "이번 달 출석"
    override val communityTitle = "커뮤니티"
    override val communityBody = "성도들이 서로 소식을 나누고 기도 제목을 올릴 수 있는 공간을 준비하고 있습니다."
    override val communityNotify = "열리면 알려주세요"
    override val rsvpNeedsAnswer = "응답 필요"
    override val rsvpByDeadline = "마감 임박순"
    override val rsvpAnswered = "응답 완료"
    override val rsvpCanChange = "변경 가능"
    override val rsvpNotGoing = "불참"
    override val rsvpMaybe = "미정"
    override val rsvpGoingNote = "행사에 참여합니다"
    override val rsvpNotGoingNote = "이번에는 참여가 어렵습니다"
    override val rsvpMaybeNote = "아직 정하지 못했어요"
    override val rsvpReminderWeek = "마감 1주 전 다시 알림"
    override val rsvpEmpty = "예정된 행사가 없습니다"
    override val rsvpEmptyBody = "참석 확인이 필요한 행사가 생기면 여기에 표시됩니다"
    override val rsvpClosedTitle = "지금은 응답할 수 없는 행사입니다"
    override val rsvpClosedBody = "응답 기간이 아니거나 취소된 행사입니다"
    override val rsvpUnreadable = "이 행사를 불러오지 못했습니다"
    override val profileEdit = "프로필 수정"
    override val profileEditSubtitle = "프로필 사진과 개인 정보 변경"
    override val profileFaithSubtitle = "예배 출석 · 묵상 · 말씀 암송"
    override val attendanceThisYear = "올해 출석"
    override val profileMinistries = "소속 사역"
    override val profileChangePhoto = "사진 변경"
    override val profilePhoto = "프로필 사진"
    override val profilePhotoNone = "프로필 사진 없음"
    override val profileCropTitle = "사진 조정"
    override val profileCropHint = "두 손가락으로 확대하고 드래그하여 위치를 조정하세요."
    override val profileCropDone = "완료"
    override val profilePhotoTooSmall = "가로와 세로가 각각 200픽셀 이상인 사진을 선택해 주세요."
    override val profilePhotoChoose = "사진 선택"
    override val profilePhotoChooseOther = "다른 사진 선택"
    override val profilePhotoRemove = "사진 삭제"
    override val profilePhotoSavesItself = "사진은 비공개로 업로드되며 완료를 누르면 저장돼요."
    override val profilePhotoUnsaved = "아직 저장되지 않음"
    override val profilePhotoPreparing = "사진 준비 중…"
    override val profilePhotoUploadingIndeterminate = "업로드 중…"
    override val profilePhotoProcessing = "서버에서 저장 중…"
    override val profilePhotoDeleting = "사진 삭제 중…"
    override val profilePhotoChecking = "사진이 저장됐는지 확인 중…"
    override val profilePhotoUncertain = "새 사진이 저장됐는지 확인하지 못했어요. 연결되면 다시 확인해 주세요."
    override val profilePhotoRecheck = "다시 확인"
    override val profileMissing = "이 계정의 프로필을 찾을 수 없어요."
    override val profilePhotoOffline = "오프라인 상태예요. 연결되면 사진을 바꿀 수 있어요."
    override val profilePhotoDeleteTitle = "프로필 사진을 삭제할까요?"
    override val profilePhotoDeleteBody = "모든 기기에서 사진 대신 이니셜이 표시돼요."
    override val profilePhotoDeleteConfirm = "삭제"
    override val profilePhotoErrorTooLarge = "사진이 너무 커요(최대 5MB). 다른 사진을 선택해 주세요."
    override val profilePhotoErrorUnsupported = "지원하지 않는 형식이에요. JPEG, PNG, HEIC 사진을 선택해 주세요."
    override val profilePhotoErrorInvalid = "사진을 읽을 수 없어요. 다른 사진을 선택해 주세요."
    override val profilePhotoErrorStorage = "지금은 사진 저장소에 연결할 수 없어요. 현재 사진은 그대로예요."
    override val profilePhotoErrorNetwork = "연결이 없어요. 현재 사진은 그대로예요."
    override val profilePhotoErrorAuth = "로그인이 만료됐어요. 다시 로그인해 주세요."
    override val profilePhotoErrorDenied = "지금은 사진을 바꿀 수 없어요."
    override val profilePhotoErrorUnavailable = "지금은 프로필을 불러올 수 없어요."
    override val profilePhotoErrorUnreadable = "선택한 사진을 불러오지 못했어요. 다른 사진을 선택해 주세요."
    override val profilePhotoErrorUnknown = "사진을 저장하지 못했어요. 현재 사진은 그대로예요."
    override fun profilePhotoUploading(percent: Int) = "업로드 중… $percent%"
    override val profileEditable = "직접 수정할 수 있는 정보"
    override val profileChurchManaged = "교회에서 관리하는 정보"
    override val profileContactPrefix = "변경이 필요하면\n"
    override val profileContactSuffix = "로 문의해 주세요."
    override val calendarMonthView = "월간"
    override val attendanceYear = "올해"
    override val attendanceRate = "출석률"
    override val attendanceRecent = "최근 출석"
    override val hidePassword = "비밀번호 숨기기"
    override val showPassword = "비밀번호 표시"

    override val initialLanguageHint = "앱에서 사용할 언어를 선택해 주세요. 나중에 설정에서 변경할 수 있어요."
    override val registerKoreanNameHint = "가능하면 성과 이름을 한글로 입력해 주세요."
    override val registerLastNameExample = "예: 홍"
    override val registerFirstNameExample = "예: 길동"
    override val bulletin = KoBulletinStrings
    override val languageTag = "ko"
    override val loginBrowserHelp get() = "안전한 로그인 창에서 이메일과 비밀번호를 입력해 주세요. 비밀번호를 잊으셨다면 그 창에서 ‘$loginForgotPassword’를 선택해 주세요."
    override val retry = "다시 시도"
    override val back = "뒤로"
    override val save = "저장"
    override val cancel = "취소"
    override val confirm = "확인"
    override val saving = "저장 중"
    override val errorOccurred = "오류가 발생했습니다"
    override val settingsGroupDisplay = "표시"
    override val settingsGroupSignIn = "로그인"
    override val settingsGroupPrivacy = "개인정보"
    override val settingsGroupNotifications = "알림"
    override val settingsPushDesc = "공지, 행사, 출석 알림을 받습니다"
    override val settingsThemeSubtitle = "앱의 화면 모드를 선택하세요"
    override val settingsLocationDenied = "시스템 설정에서 위치 접근을 허용해 주세요"
    override val settingsDeleteAccount = "계정 삭제"
    override val deleteAccountTitle = "계정을 삭제할까요?"
    override val deleteAccountBody = "즉시 로그아웃되며 더 이상 앱을 사용할 수 없습니다.\n\n로그인 정보, 프로필, 사진, 교인 명단 정보는 30일 후 영구적으로 삭제됩니다. 출석 기록은 이름 없이만 보관됩니다.\n\n30일 안에 마음이 바뀌면 교회 담당자에게 문의해 주세요."
    override val deleteAccountContinue = "계속"
    override val deleteAccountConfirmTitle = "정말 계정을 삭제할까요?"
    override val deleteAccountConfirmBody = "앱에서 직접 되돌릴 수 없습니다."
    override val deleteAccountConfirm = "계정 삭제"
    override val deleteAccountDeleting = "삭제 중…"
    override val deleteAccountUnconfirmed = "삭제 여부를 확인하지 못했습니다. 연결을 확인한 뒤 다시 시도해 주세요."
    override val deleteAccountRefused = "계정이 삭제되지 않았습니다. 잠시 후 다시 시도해 주세요."
    override val errorTitle = "문제가 발생했습니다"
    override val errorBody = "페이지를 불러오지 못했습니다. 연결을 확인한 뒤 다시 시도해 주세요."
    override val errorRetry = "다시 시도"
    override val errorGoHome = "홈으로"
    override val errorRequired = "필수 항목입니다"
    override val errorInvalidEmail = "올바른 이메일을 입력해주세요"
    override val errorPasswordRequirements = "비밀번호 조건을 충족하지 않습니다"
    override val errorDateIncomplete = "날짜를 완전히 입력해주세요 (YYYY.MM.DD)"
    override val errorDateInvalid = "유효하지 않은 날짜입니다"
    override val errorInvalidPostcode = "올바른 우편번호를 입력해주세요 (5자리)"
    override val errorInvalidCity = "올바른 도시명을 입력해주세요"
    override val errorInvalidHouseNumber = "올바른 번지수를 입력해주세요 (예: 5, 12a)"
    override val registerEmailAlreadyRegistered = "이미 가입된 이메일입니다. 로그인하거나 다른 이메일 주소를 사용해주세요."
    override val registerFailed = "회원가입에 실패했습니다. 다시 시도해주세요."
    override val registerSuccessLogin = "등록 성공했습니다. 로그인 해주세요."
    // Notice carried to the login screen after registering (#168)
    override val noticeRegisteredTitle = "가입 신청이 완료되었습니다"
    override val noticeVerifyEmailBody = "이메일을 확인한 뒤 로그인해 주세요."
    override val noticeRegisteredBody = "로그인해 주세요."
    override val noticeAccountDeletedTitle = "계정이 삭제되었습니다"
    override val noticeAccountDeletedBody = "로그아웃되었습니다. 개인정보는 30일 후 영구적으로 삭제됩니다."
    // Attendance history list (#110)
    override val attendancePresent = "출석"
    override val attendanceAbsent = "미출석"
    override val attendanceNoRecords = "아직 출석 기록이 없습니다"
    // 행사 참석 entry on 출석 현황 (#163)
    override val rsvpPendingCount = "응답하지 않은 행사 {n}건"
    override val rsvpAllAnswered = "모든 행사에 응답했습니다"
    override val rsvpPendingHint = "참석 여부를 알려주세요"
    override val rsvpAllAnsweredHint = "응답 내역을 확인해 보세요"
    // Attendance history calendar (#164)
    override val attendanceHistoryTitle = "출석 확인"
    override val attendanceViewAll = "전체 보기"
    override val attendanceDayServices = "{month} {day}일 예배"
    override val attendanceCount = "{n}건"
    override val attendanceNoneThisDay = "이 날은 출석 기록이 없습니다"
    override val attendanceLoadFailed = "출석 기록을 불러오지 못했습니다"
    override val attendanceCheckInNotAllowed = "출석 체크를 할 수 없는 계정 상태입니다. 담당 순장이나 관리자에게 문의하세요."
    override val attendanceRetry = "다시 시도"
    override val attendanceCheckedInAt = "{time} 출석"
    // Register form — chrome, field labels and the password checklist
    override val registerTitle = "회원가입"
    override val registerHeadline = "함께 시작해요"
    override val registerSubtitle = "가입 신청 후 담당자의 승인을 거쳐 이용하실 수 있습니다."
    override val registerRequiredLegend = "* 표시는 필수 항목입니다"
    override val registerMissingRequired = "필수 항목을 모두 입력해 주세요"
    override val registerUnavailableTitle = "현재 가입 신청이 불가능합니다"
    override val registerUnavailableBody = "오류가 발생하여 가입 신청을 완료할 수 없습니다. 잠시 후 다시 시도해 주세요."
    override val registerUnavailableContactPrefix = "문제가 계속되면 "
    override val registerUnavailableTeam = "DN 청년부 개발팀"
    override val registerUnavailableContactSuffix = "에 문의해 주세요."
    override val registerSubmit = "가입 신청하기"
    override val registerSubmitting = "신청 중…"
    override val fieldLastName = "성"
    override val fieldFirstName = "이름"
    override val fieldEmail = "이메일"
    override val fieldPhone = "전화번호"
    override val phoneCountryPickerTitle = "국가번호 선택"
    override fun phoneCountryPickerPreselected(country: String) = "기기 지역에서 미리 선택됩니다 · $country"
    override val phoneCountrySearchPlaceholder = "국가명 또는 번호 검색"
    override val phoneCountryFrequent = "자주 사용"
    override val phoneCountryAll = "전체 국가 · 가나다순"
    override val phoneCountryTapToApply = "탭하면 바로 적용됩니다"
    override val fieldPassword = "비밀번호"
    override val fieldBirthDate = "생년월일"
    override val fieldIdentityStatus = "신분"
    override val identityStatusPlaceholder = "선택해 주세요"
    override val identityStatusPickerTitle = "신분 선택"
    override val identityStatusPickerHint = "현재 상황에 가장 가까운 항목을 골라 주세요"
    override val identityEmployee = "직장인"
    override val identityUniversityStudent = "대학생/대학원생"
    override val identityExamPreparation = "입시 준비"
    override val identityWorkingHoliday = "워킹홀리데이"
    override val identityExchangeStudent = "교환학생"
    override val identitySelfEmployed = "자영업"
    override val identityExpatriate = "주재원"
    override val identityJobSeeking = "구직 중"
    override val fieldWorkOrSchool = "소속"
    override val workOrSchoolPlaceholder = "학교명 / 직장명"
    override val fieldStreet = "도로명"
    override val fieldHouseNumber = "번지"
    override val fieldZipCode = "우편번호"
    override val fieldCity = "도시"
    override val passwordRuleLength = "8자 이상"
    override val passwordRuleCase = "대문자와 소문자 포함"
    override val passwordRuleDigit = "숫자 포함"
    override val passwordRuleSpecial = "특수문자 포함"
    override val passwordRuleNotEmail = "이메일 주소와 다름"
    override val laterButton = "나중에"
    override val allowPermission = "권한 허용"
    override val navHome = "홈"
    override val navNews = "소식"
    override val navCalendar = "캘린더"
    override val navAlbum = "앨범"
    override val navProfile = "프로필"
    override val navAttendance = "출석 체크"
    override val notifications = "알림"
    override val unreadNotifications = "읽지 않은 알림"
    override val notificationsTitle = "알림"
    override val backToNotifications = "알림 목록으로"
    override val notificationsEmpty = "알림이 오면 여기에 표시됩니다"
    override val notificationsReadAll = "모두 읽음"
    override val notificationsDeleteAll = "모두 삭제"
    override val notificationsDelete = "삭제"
    override val moreOptions = "더 보기"
    override val notificationsToday = "오늘"
    override val notificationsYesterday = "어제"
    override val notificationsEarlier = "이전"
    override val notificationsError = "알림을 불러오지 못했습니다"
    override val notificationTimeJustNow = "방금 전"
    override fun notificationTimeMinutesAgo(minutes: Int) = "${minutes}분 전"
    override fun notificationTimeHoursAgo(hours: Int) = "${hours}시간 전"
    override fun notificationTimeDaysAgo(days: Int) = "${days}일 전"
    override val checkInReminder = "교회에 오셨나요? 체크인 꼭 해주세요🙏 감사합니다!"
    override val attendanceChannelName = "출석 알림"
    override val attendanceChannelDescription = "교회 도착 시 출석 체크 알림"
    override val announcementChannelName = "공지 알림"
    override val pushPrimingTitle = "새 소식을 놓치지 마세요"
    override val pushPrimingBody = "새로운 공지가 올라오면 알려드릴게요"
    override val pushPrimingEnable = "알림 켜기"
    override val settingsPushToggle = "푸시 알림"
    override val settingsPushPermissionOffTitle = "알림이 꺼져 있습니다"
    override val settingsPushOpenSystemSettings = "휴대폰 설정 열기"
    override val settingsPushSaveFailed = "저장하지 못했습니다. 다시 시도해주세요"
    override val profileLogout = "로그아웃"
    override val profileTimeTogether = "함께한 시간"
    override val profileQtRecord = "QT 기록"
    override val profileMemorizationRecord = "암송 기록"
    override fun profileTimeTogetherValue(years: Int, months: Int) = when {
        years > 0 && months > 0 -> "${years}년 ${months}개월"
        years > 0 -> "${years}년"
        months > 0 -> "${months}개월"
        else -> "새 가족"
    }
    override val profileLanguage = "언어"
    override val selectLanguage = "언어 선택"
    override val profileTheme = "테마"
    override val selectTheme = "테마 선택"
    override val themeSystem = "시스템"
    override val themeLight = "라이트"
    override val themeDark = "다크"
    override val profileAppLock = "앱 잠금 (Face ID / Touch ID)"
    override val appLockUnavailable = "기기에 등록된 생체 인증이 없습니다"
    override val lockTitle = "잠금"
    override val lockSubtitle = "계속하려면 DN 앱 잠금을 해제하세요"
    override val lockUnlockButton = "잠금 해제"
    override val lockUsePassword = "비밀번호로 로그인"
    override val profileFaceIdLogin = "Face ID 로그인"
    override val faceIdLoginDesc = "Face ID / Touch ID로 자동 로그인합니다"
    override val faceIdDenied = "iPhone 설정에서 이 앱의 Face ID 사용을 허용해주세요"
    override val biometricsUnavailableNow = "지금은 생체 인증을 사용할 수 없습니다"
    override val faceIdSetupTitle = "비밀번호 확인"
    override val faceIdSetupSubtitle = "한 번만 입력하면 다음부터 Face ID로 로그인합니다."
    override val loginForgotPassword = "비밀번호를 잊으셨나요?"
    override val loginUseFaceId = "다음에 Face ID로 로그인"
    override val loginSignInWithFaceId = "Face ID로 로그인"
    override val profileKeepSignedIn = "로그인 상태 유지"
    override val keepSignedInDesc = "앱을 다시 열어도 로그인 상태를 유지합니다"
    override val profileLocationSharing = "위치 공유"
    override val arrivalReminder = "교회 도착 알림"
    override val arrivalNeedsLocation = "먼저 위치 공유를 켜고 정확한 위치를 허용해 주세요."
    override val arrivalDescription = "예배를 위해 교회에 도착하면 출석 체크를 알려 드립니다. 알림 권한이 필요합니다."
    override val arrivalDenied = "Android 설정에서 정확한 위치를 항상 허용한 후 도착 알림을 다시 켜 주세요."
    override val arrivalDisclosure = "Hanmaum Church DN은 예배를 위해 교회에 도착할 때 출석 체크를 알려 드리기 위해 앱이 닫혀 있거나 사용 중이 아닐 때도 백그라운드에서 정확한 위치를 사용합니다. 도착 여부는 기기에서 확인하며 자동으로 출석 처리하지 않습니다. 권한 요청 시 권한 → 위치에서 ‘항상 허용’을 선택해 주세요. 동의하지 않아도 직접 출석 체크를 할 수 있습니다."
    override val locationSharingDesc = "출석 체크 시 현재 위치가 함께 전송됩니다"
    override val sectionThisMonth = "이번 달"
    override val sectionLastMonth = "지난 달"
    override val sectionEarlier = "이전"
    override val announcementUnavailableTitle = "이 소식은 더 이상 볼 수 없어요"
    override val announcementUnavailableBody = "게시 기간이 종료되었거나 삭제되었어요."
    override val announcementUnavailableAction = "소식 전체 보기"
    override val labelEmail = "이메일"
    override val labelPhone = "전화번호"
    override val labelStreet = "주소"
    override val labelHouseNumber = "번지"
    override val labelZipCode = "우편번호"
    override val labelCity = "도시"
    override val ministryListTitle = "사역"
    override val ministryListSubtitle = "교회의 다양한 사역을 만나보세요"
    override val ministryListEmpty = "등록된 사역이 없습니다"
    override val aboutMinistriesBody = "청년들이 함께할 수 있는\n사역팀을 만나보세요."
    override val aboutPastorsTitle = "목회자 소개"
    override val aboutPastorsBody = "우리 교회를 섬기는 목회자들을\n곧 소개할게요."
    override val aboutComingSoon = "Coming soon"
    override val newsFeatured = "주요 소식"
    override val newsReadFull = "전체 보기 →"
    override val newsDetails = "자세히 보기 →"
    override val newsEmpty = "소식이 없습니다"
    override val churchName = "한마음 교회"
    override val share = "공유"
    override val albumPhotoCount = "{n}장"
    override val attendanceServiceDayOnly = "출석 체크는 예배 당일에만 가능합니다"
    override val attendanceWindow = "출석 시간: {start} ~ {end}"
    override val attendanceCheckIn = "출석 체크"
    override val attendanceNotInWindow = "출석 시간이 아닙니다"
    override val ministryApplyUnavailable = "준비중입니다."
    override val ministryApplyUnavailableContact = "담당자에게 문의 바랍니다."
    override val ministryAbout = "소개"
    override val ministryRequirements = "지원 자격"
    override val ministrySchedule = "일정"
    override val ministryContact = "문의"
    override fun ministryLeaderName(name: String) = "$name 리더"
    override val ministryNoLeader = "리더 미정"
    override val ministryFactLeader = "리더"
    override val ministryMeetingTime = "모임 시간"
    override val ministryPlace = "장소"
    override val ministryDetailTitle = "사역"
    override val ministryDetailEyebrow = "함께 섬기는 자리"
    override val ministryFactStatus = "상태"
    override val ministryRecruiting = "모집 중"
    override val ministryRecruitingClosed = "모집 마감"
    override val ministryHeartTitle = "우리의 마음"
    override val ministryApply = "신청하기"
    override fun ministryMemberCount(count: Int) = "${count}명"
    override val profileEmailUnverified = "미인증"
    override val checkStatus = "승인 상태 확인"
    override val albumEmpty = "아직 사진이 없습니다"
    override val albumsEmpty = "앨범이 없습니다"
    override val comingSoon = "준비 중입니다"
    override val list = "목록"
    override val months = listOf("", "1월", "2월", "3월", "4월", "5월", "6월",
        "7월", "8월", "9월", "10월", "11월", "12월")
    override val yearSuffix = "년"
    override val pendingTitle = "가입 대기 중"
    override val rejectedTitle = "가입이 승인되지 않았습니다"
    override val rejectedBody = "$appBrand 소속으로 등록되지 않았습니다.\n문의는 아래 주소로 부탁드립니다."
    override val rejectedContactLabel = "문의"
    override val pendingBody = "가입 신청이 완료되었습니다.\n관리자가 곧 신청을 검토할 예정입니다."
    override val calendarPrevMonth = "이전 달"
    override val calendarNextMonth = "다음 달"
    override val calendarEventsThisMonth = "이번 달 행사"
    override val calendarNoEvents = "이벤트 없음"
    override val calendarNoEventsThisDay = "이 날은 행사가 없습니다"
    override val calendarAllDay = "하루 종일"
    override val calendarLoadFailed = "캘린더를 불러오지 못했습니다."
    override val dayHeaders = listOf("일", "월", "화", "수", "목", "금", "토")
    override val attendanceNoService = "오늘은 예배가 없습니다"
    override val attendanceCheckedIn = "출석 완료!"
    override val attendanceReady = "출석 가능"
    override val attendanceLocation = "위치"
    override val floorPlanTitle = "교회 지도"
    override val stairs = "계단"
    override val mapView = "지도"
    override val findRoom = "공간 찾기"
    override val closeRoom = "공간 상세 닫기"
    override val rsvpSheetTitle = "행사 참석"
    override val rsvpMultiHeader = "참석할 행사"
    override val rsvpAttend = "참석하기"
    override val rsvpAttendShort = "참석"
    override val rsvpLater = "나중에"
    override val rsvpDone = "참석 완료"
    override val rsvpAnnouncementCta = "행사 참석하기"
    private val rsvpWeekdays = listOf("월", "화", "수", "목", "금", "토", "일")
    override fun rsvpDate(date: LocalDate, includeWeekday: Boolean): String {
        val value = "${months[date.month.ordinal + 1]} ${date.day}일"
        return if (includeWeekday) "$value (${rsvpWeekdays[date.dayOfWeek.ordinal]})" else value
    }
    override fun rsvpDeadline(date: String) = "응답 마감 $date"
    override fun rsvpRespondedOn(date: String) = "$date 응답"
    override fun rsvpReminderHint(date: String) = "미정 · ${date}에 한 번 더 알림"
    override fun rsvpSheetDeadline(date: String) = "${date}까지 응답해 주세요 · 인원 확정에 필요합니다"
    override val settingsTitle = "설정"
    override val personalInfoTitle = "개인 정보"
    override val labelBirthDate = "생년월일"
    override val labelDivision = "교구"
    override val labelGroup = "순"
    override val labelName = "이름"
    override val lockedFieldHint = "교회에서 관리하는 정보입니다"
    override val profileSaved = "저장되었습니다"
    override val selectDate = "날짜 선택"
    override val markRecitation = "오늘의 말씀 암송 완료"
    override val markQuietTime = "오늘의 묵상 완료"
    override val verseTodayTitle = "큐티 말씀"
    override val verseReadAction = "읽기"
    override val verseWeeklyTitle = "암송 말씀"
    override val verseSundayServiceTitle = "주일 말씀"
    override val verseSundayServiceHint = "설교 본문으로 함께 읽어요"
    override fun verseRecordsUnavailable(reason: String) = "기록을 불러오지 못했어요. 다시 시도해 주세요."
    override fun verseStreakRatio(marked: Int, total: Int) = "$marked/${total}일"
    override fun verseRecordDaysValue(days: Long) = "${days}일"
    override val verseWeeklyEmpty = "아직 등록된 암송 구절이 없습니다"
    override val verseWeeklyUnavailable = "말씀을 불러오지 못했습니다"
    override fun verseWeeklyRemembered(reference: String) = "지난 구절 · $reference"
    override fun verseWeekRange(startMonth: Int, startDay: Int, endMonth: Int, endDay: Int) =
        "${months[startMonth]} ${startDay}일 ~ ${months[endMonth]} ${endDay}일"

    override val faithLife = faithKo
    override val faithLifeTitle = "믿음 생활"
    override val myApplicationsTitle = "나의 신청 확인하기"
    override val myApplicationsMenuSubtitle = "양육 · 사역 신청 내역과 진행 상황"
    override val myApplicationsEmpty = "아직 신청한 내역이 없습니다."
    override val myApplicationsError = "신청 내역을 불러오지 못했습니다."
    override val myApplicationsServeComingSoon = "준비중입니다."

    override val nurtureTitle = "양육"
    override val nurtureEyebrow = "말씀 안에서 자라기"
    override val nurtureOpen = "신청 가능"
    override val nurtureClosed = "신청 마감"
    override val nurtureAlwaysOpen = "상시 접수"
    override val nurtureUnavailable = "준비중입니다."
    override val nurtureUnavailableContact = "담당자에게 문의 바랍니다."
    override val nurtureEmpty = "현재 신청할 수 있는 양육이 없습니다."
    override val nurtureFilterAll = "전체"
    override val nurtureFilterEmpty = "해당하는 과정이 없습니다."
    override fun nurtureDeadlineOpen(end: String) = "${end}까지"
    override fun nurtureDeadlineClosed(end: String) = "$end 마감"
    override val nurturePeriod = "기간"
    override val nurtureTime = "시간"
    override val nurturePlace = "장소"
    override val nurtureLeader = "인도"
    override val nurtureAudience = "이런 분께 권합니다"
    override val nurtureCourseSelect = "과정 선택"
    override val nurtureSelectedCourse = "신청 과정"
    override val nurtureApply = "신청하기"
    override val nurtureClosedHint = "지금은 신청 기간이 아닙니다. 다음 모집을 기다려 주세요."
    override val nurtureCourseNotEligible = "신청할 수 없는 과정입니다"
    override val nurtureStatusTitle = "신청 현황"
    override val nurtureStatusCourse = "과정"
    override val nurtureStatusAppliedOn = "신청일"
    override val nurtureCancel = "신청 취소"
    override val nurtureStatusApplied = "신청완료"
    override val nurtureStatusEnrolled = "참여확정"
    override val nurtureStatusInProgress = "진행중"
    override val nurtureStatusCompleted = "수료"
    override val nurtureStatusDropped = "취소됨"
    override val nurtureStatusUnknown = "확인중"
    override val nurtureCancelConfirmTitle = "신청을 취소할까요?"
    override val nurtureCancelConfirmBody = "자리가 다시 열립니다. 다시 참여하려면 새로 신청해야 합니다."
    override val nurtureCancelConfirmAction = "취소하기"
    override val nurtureAbortConfirmTitle = "진행 중인 양육을 중단할까요?"
    override val nurtureAbortConfirmBody = "중단하면 수료로 기록되지 않습니다. 다시 참여하려면 새로 신청해야 합니다."
    override val nurtureAbortConfirmAction = "중단하기"
    override val nurtureCancelKeep = "닫기"
    override val nurtureCancelBusy = "취소 중…"
    override val nurtureCancelFailedTitle = "취소하지 못했습니다."
    override val nurtureCancelFailedBody = "신청 상태는 그대로입니다. 잠시 후 다시 시도해주세요."
    override val nurtureCancelNotAllowedTitle = "이미 수료한 양육입니다."
    override val nurtureCancelNotAllowedBody = "수료 기록은 취소할 수 없습니다. 문의는 담당자에게 부탁드립니다."
    override val nurtureCancelGoneTitle = "신청 내역을 찾을 수 없습니다."
    override val nurtureCancelGoneBody = "이미 취소되었거나 사무실에서 처리된 것 같습니다. 최신 상태를 다시 불러옵니다."
    override fun nurtureWindow(start: String, end: String) = "신청 $start – $end"
    override fun nurtureWindowUntil(end: String) = "신청 ~ $end"
    override fun nurtureWindowFrom(start: String) = "신청 $start ~"
    override fun nurtureMonthDay(month: Int, day: Int) = "${month}월 ${day}일"
    override fun nurtureFullDate(year: Int, month: Int, day: Int) = "${year}년 ${month}월 ${day}일"
    override fun nurtureStarts(date: String) = "$date 시작"
    override fun nurtureWeeks(weeks: Int) = "${weeks}주"
    override fun nurtureWeekly(day: String) = "매주 ${day}요일"
    override fun nurtureMinutes(minutes: Int) = "${minutes}분"

    override val nurtureFormBasicGroup = "기본 정보"
    override val nurtureFormBasicHint = "이름과 생년월일은 프로필 정보라 여기서 바꿀 수 없습니다. 그 밖의 내용은 이번 신청에만 쓰이고 프로필에는 반영되지 않습니다."
    override val nurtureFormChurchGroup = "교회 정보"
    override val nurtureFormExperienceGroup = "양육 경험"
    override val nurtureFormExperienceHint = "해당하는 내용만 적어 주세요."
    override val nurtureFormRequired = "필수"
    override val nurtureFormOptional = "선택"
    override val nurtureFormChoose = "선택해 주세요"
    override val nurtureFormMissingInProfile = "프로필에 없는 정보입니다. 여기에 입력해 주세요."
    override val nurtureFormErrorRequired = "필수 항목입니다."
    override val nurtureFormErrorEmail = "올바른 이메일 주소를 입력해 주세요."
    override val nurtureFormErrorDate = "존재하지 않는 날짜입니다."
    override val nurtureFormErrorPhone = "숫자로 된 휴대폰 번호를 입력해 주세요."
    override val nurtureFormErrorChoice = "항목 중 하나를 선택해 주세요."
    override val nurtureFormConsent = "개인정보 수집 및 이용에 동의합니다"
    override val nurtureFormConsentBody = "신청 처리를 위해 입력한 정보가 한마음교회 양육 담당자에게 전달됩니다."
    override val nurtureFormSubmitting = "신청 중…"
    override val nurtureFormRetry = "다시 신청하기"
    override val nurtureFormFull = "정원 마감"
    override val nurtureFormNotEligible = "신청 불가"
    override val nurtureFormSuccessTitle = "신청이 완료되었습니다"
    override fun nurtureFormSuccessBody(courseName: String) = "$courseName · 담당자가 확인 후 연락드립니다."
    override val nurtureFormKeptInput = "입력하신 내용은 그대로 남아 있습니다."
    override val nurtureFormFullTitle = "정원이 마감되었습니다."
    override val nurtureFormFullBody = "다른 반이 열려 있다면 과정을 다시 선택해 주세요."
    override val nurtureFormClosedTitle = "신청 기간이 마감되었습니다."
    override val nurtureFormClosedBody = "다음 모집 때 다시 신청해 주세요."
    override val nurtureFormAlreadyTitle = "이미 신청한 양육입니다."
    override val nurtureFormAlreadyBody = "신청 현황에서 진행 상태를 확인할 수 있습니다."
    override val nurtureFormNotEligibleTitle = "신청할 수 없는 반입니다."
    override val nurtureFormInvalidTitle = "입력값을 확인해 주세요."
    override val nurtureFormInvalidBody = "표시된 항목을 고친 뒤 다시 신청해 주세요."
    override val nurtureFormFailedTitle = "신청하지 못했습니다."
    override val nurtureFormFailedBody = "잠시 후 다시 시도해 주세요."
    override val nurtureFieldName = "이름"
    override val nurtureFieldBirthDate = "생년월일"
    override val nurtureFieldEmail = "이메일"
    override val nurtureFieldPhone = "휴대폰"
    override val nurtureFieldGender = "성별"
    override val nurtureFieldBaptized = "세례"
    override val nurtureFieldBaptizeType = "세례 구분"
    override val nurtureFieldResidence = "거주지"
    override val nurtureFieldGyogu = "교구"
    override val nurtureFieldSoon = "순"
    override val nurtureFieldChildren = "가족 정보"
    override val nurtureFieldHistory = "받은 양육"
    override val nurtureFieldWaiting = "신청해 둔 양육"
    override val nurtureFieldRunning = "진행 중인 양육"
    override val nurtureFieldComment = "기타 문의"
    override val nurtureFieldHistoryPlaceholder = "예) 큐베세 / 2017년 5월 / 한마음교회"
    override val nurtureOptionFemale = "여성"
    override val nurtureOptionMale = "남성"
    override val nurtureOptionInfantBaptism = "유아세례"
    override val nurtureOptionChildBaptism = "아동세례"
    override val nurtureOptionConfirmation = "입교"
    override val nurtureOptionBaptism = "세례"
    override val nurtureOptionUnbaptized = "미세례"
    override val serveTitle = "단기 사역"
    override val serveEmpty = "예정된 단기 사역이 없어요"
    override val serveEmptyBody = "새로운 일이 올라오면 여기에 보여요."
    override val serveNotAllowed = "이용할 수 없어요"
    override val serveNotAllowedBody = "이 계정에는 단기 사역을 볼 권한이 없어요."
    override val serveLoadFailed = "내용을 불러오지 못했어요"
    override val serveLoadFailedBody = "연결을 확인하고 다시 시도해 주세요."
    override val serveCategoryCleaning = "청소·정리"
    override val serveCategoryWorship = "찬양·예배"
    override val serveCategoryService = "나눔·봉사"
    override val serveCategoryOther = "기타"
    override val serveOpenToAll = "누구나 참여할 수 있어요."
    override val serveQualificationRequired = "자격 필요"
    override val serveTime = "일시"
    override val servePlace = "장소"
    override val serveContact = "담당자"
    override val serveSpots = "신청 인원"
    override val serveEligibility = "참여 자격"
    override val serveDescription = "안내"
    override val serveRegister = "신청하기"
    override val serveRegistering = "신청 중…"
    override val serveRegistered = "신청이 완료되었어요"
    override val serveRegisteredBadge = "신청 완료"
    override val serveFull = "마감"
    override val serveStarted = "이미 시작되었어요"
    override val serveCancelled = "취소됨"
    override val serveRegisterFailed = "신청하지 못했어요. 연결을 확인해 주세요."
    override val serveRefreshFailed = "최신 정보를 불러오지 못했어요."
    override val serveNotFound = "찾을 수 없어요"
    override val serveNotFoundBody = "삭제되었거나 더 이상 볼 수 없는 단기 사역이에요."
    override val serveCountUnavailable = "확인할 수 없어요"
    override val serveBackToList = "목록으로"
    override fun serveCount(count: Long, capacity: Int) = "$count/${capacity}명"
    override fun serveCardCount(count: Long, capacity: Int) = "$count / ${capacity}명"
    override fun serveDateTime(date: String, weekday: String, time: String) = "$date ($weekday) $time"
    override fun serveTimeOfDay(isPm: Boolean, clock: String) = if (isPm) "오후 $clock" else "오전 $clock"
}

/** The string set for [locale]; for code that runs outside Compose, where [LocalStrings] is unavailable. */
fun appStringsFor(locale: AppLocale): AppStrings = when (locale) {
    AppLocale.EN -> EnStrings
    AppLocale.KO -> KoStrings
}
