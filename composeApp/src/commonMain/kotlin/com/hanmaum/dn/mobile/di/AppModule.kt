package com.hanmaum.dn.mobile.di

import com.hanmaum.dn.mobile.features.profile.domain.ProfileDraftRepository
import com.hanmaum.dn.mobile.features.consent.domain.repository.ConsentRepository
import com.hanmaum.dn.mobile.features.consent.domain.repository.ConsentSessionRepository
import com.hanmaum.dn.mobile.features.consent.data.repository.ConsentRepositoryImpl
import com.hanmaum.dn.mobile.features.consent.data.repository.ConsentSessionRepositoryImpl
import com.hanmaum.dn.mobile.features.consent.presentation.ConsentViewModel
import com.hanmaum.dn.mobile.features.consent.data.repository.privacyPolicyLink
import com.hanmaum.dn.mobile.BuildKonfig
import com.hanmaum.dn.mobile.core.presentation.LanguageViewModel
import com.hanmaum.dn.mobile.core.data.repository.LocaleRepositoryImpl
import com.hanmaum.dn.mobile.core.data.repository.AttendancePreferencesImpl
import com.hanmaum.dn.mobile.core.security.InstallationGuard
import com.hanmaum.dn.mobile.core.data.repository.VersePreferencesImpl
import com.hanmaum.dn.mobile.core.data.repository.AuthPreferencesImpl
import com.hanmaum.dn.mobile.core.data.repository.LocationPreferencesImpl
import com.hanmaum.dn.mobile.core.data.repository.ThemeRepositoryImpl
import com.hanmaum.dn.mobile.core.data.repository.TokenStorageImpl
import com.hanmaum.dn.mobile.core.domain.repository.LocaleRepository
import com.hanmaum.dn.mobile.core.domain.repository.AttendancePreferences
import com.hanmaum.dn.mobile.core.domain.repository.VersePreferences
import com.hanmaum.dn.mobile.core.domain.repository.AuthPreferences
import com.hanmaum.dn.mobile.core.notification.NotificationRouter
import com.hanmaum.dn.mobile.core.domain.repository.LocationPreferences
import com.hanmaum.dn.mobile.core.domain.repository.ThemeRepository
import com.hanmaum.dn.mobile.core.domain.repository.TokenStorage
import com.hanmaum.dn.mobile.core.network.ConsentRequiredSignal
import com.hanmaum.dn.mobile.core.network.createHttpClient
import com.hanmaum.dn.mobile.core.push.NotificationPermissionPrompt
import com.hanmaum.dn.mobile.core.push.PushPreferences
import com.hanmaum.dn.mobile.core.push.PushPreferencesImpl
import com.russhwolf.settings.Settings
import com.hanmaum.dn.mobile.features.bulletin.data.repository.BulletinRepositoryImpl
import com.hanmaum.dn.mobile.features.bulletin.domain.repository.BulletinRepository
import com.hanmaum.dn.mobile.features.bulletin.presentation.BulletinViewModel
import com.hanmaum.dn.mobile.features.announcement.data.repository.AnnouncementRepositoryImpl
import com.hanmaum.dn.mobile.features.announcement.domain.repository.AnnouncementRepository
import com.hanmaum.dn.mobile.features.announcement.presentation.AnnouncementDetailViewModel
import com.hanmaum.dn.mobile.features.announcement.presentation.AnnouncementListViewModel
import com.hanmaum.dn.mobile.features.announcement.presentation.HomeViewModel
import com.hanmaum.dn.mobile.core.data.repository.EventRsvpPreferencesImpl
import com.hanmaum.dn.mobile.core.domain.repository.EventRsvpPreferences
import com.hanmaum.dn.mobile.features.attendance.data.repository.AttendanceRepositoryImpl
import com.hanmaum.dn.mobile.features.attendance.domain.repository.AttendanceRepository
import com.hanmaum.dn.mobile.features.attendance.presentation.AttendanceViewModel
import com.hanmaum.dn.mobile.features.attendance.presentation.history.AttendanceHistoryViewModel
import com.hanmaum.dn.mobile.features.events.data.repository.EventRsvpRepositoryImpl
import com.hanmaum.dn.mobile.features.events.domain.repository.EventRsvpRepository
import com.hanmaum.dn.mobile.features.events.presentation.EventRsvpViewModel
import com.hanmaum.dn.mobile.features.geofence.data.repository.CheckInReminderStoreImpl
import com.hanmaum.dn.mobile.features.geofence.data.repository.ChurchLocationRepositoryImpl
import com.hanmaum.dn.mobile.features.geofence.domain.GeofenceCoordinator
import com.hanmaum.dn.mobile.features.geofence.domain.repository.CheckInReminderStore
import com.hanmaum.dn.mobile.features.geofence.domain.repository.ChurchLocationRepository
import com.hanmaum.dn.mobile.features.login.data.repository.AuthRepositoryImpl
import com.hanmaum.dn.mobile.features.login.data.repository.CityLookupRepositoryImpl
import com.hanmaum.dn.mobile.features.login.domain.repository.AuthRepository
import com.hanmaum.dn.mobile.features.login.domain.repository.CityLookupRepository
import com.hanmaum.dn.mobile.features.login.presentation.LoginViewModel
import com.hanmaum.dn.mobile.features.login.presentation.RegisterViewModel
import com.hanmaum.dn.mobile.features.verse.data.repository.VerseRecordRepositoryImpl
import com.hanmaum.dn.mobile.features.verse.data.repository.VerseRepositoryImpl
import com.hanmaum.dn.mobile.features.verse.domain.repository.VerseRecordRepository
import com.hanmaum.dn.mobile.features.verse.domain.repository.VerseRepository
import com.hanmaum.dn.mobile.features.member.data.repository.MemberRepositoryImpl
import com.hanmaum.dn.mobile.features.member.data.repository.LocalMemberDataImpl
import com.hanmaum.dn.mobile.features.member.domain.repository.AccountRepository
import com.hanmaum.dn.mobile.features.member.domain.repository.LocalMemberData
import com.hanmaum.dn.mobile.features.member.domain.repository.MemberRepository
import com.hanmaum.dn.mobile.features.notification.domain.NotificationReadReceipts
import com.hanmaum.dn.mobile.features.notification.data.repository.NotificationRepositoryImpl
import com.hanmaum.dn.mobile.features.notification.domain.repository.NotificationRepository
import com.hanmaum.dn.mobile.features.notification.presentation.NotificationListViewModel
import com.hanmaum.dn.mobile.features.notification.presentation.NotificationSettingsViewModel
import com.hanmaum.dn.mobile.features.ministry.data.repository.MinistryRepositoryImpl
import com.hanmaum.dn.mobile.features.ministry.domain.repository.MinistryRepository
import com.hanmaum.dn.mobile.features.ministry.presentation.detail.MinistryDetailViewModel
import com.hanmaum.dn.mobile.features.ministry.presentation.list.MinistryListViewModel
import com.hanmaum.dn.mobile.features.serve.data.repository.ServeRepositoryImpl
import com.hanmaum.dn.mobile.features.serve.domain.repository.ServeRepository
import com.hanmaum.dn.mobile.features.serve.presentation.detail.ServeDetailViewModel
import com.hanmaum.dn.mobile.features.serve.presentation.list.ServeListViewModel
import com.hanmaum.dn.mobile.features.training.data.repository.TrainingRepositoryImpl
import com.hanmaum.dn.mobile.features.training.domain.repository.TrainingRepository
import com.hanmaum.dn.mobile.features.training.presentation.detail.TrainingDetailViewModel
import com.hanmaum.dn.mobile.features.training.presentation.list.TrainingListViewModel
import com.hanmaum.dn.mobile.features.training.presentation.myapplications.MyApplicationsViewModel
import com.hanmaum.dn.mobile.features.album.data.repository.AlbumCacheRepositoryImpl
import com.hanmaum.dn.mobile.features.album.data.repository.AlbumDetailRepositoryImpl
import com.hanmaum.dn.mobile.features.album.data.repository.AlbumsRepositoryImpl
import com.hanmaum.dn.mobile.features.album.domain.repository.AlbumCacheRepository
import com.hanmaum.dn.mobile.features.album.domain.repository.AlbumDetailRepository
import com.hanmaum.dn.mobile.features.album.domain.repository.AlbumsRepository
import com.hanmaum.dn.mobile.features.album.presentation.AlbumDetailViewModel
import com.hanmaum.dn.mobile.features.album.presentation.albums.AlbumsViewModel
import com.hanmaum.dn.mobile.features.calendar.data.repository.CalendarRepositoryImpl
import com.hanmaum.dn.mobile.features.calendar.domain.repository.CalendarRepository
import com.hanmaum.dn.mobile.features.calendar.presentation.CalendarViewModel
import com.hanmaum.dn.mobile.features.floorplan.data.repository.FloorPlanRepositoryImpl
import com.hanmaum.dn.mobile.features.floorplan.domain.repository.FloorPlanRepository
import com.hanmaum.dn.mobile.features.floorplan.presentation.FloorPlanViewModel
import com.hanmaum.dn.mobile.features.pending.presentation.PendingViewModel
import com.hanmaum.dn.mobile.features.pending.presentation.SplashViewModel
import com.hanmaum.dn.mobile.features.profile.presentation.DeleteAccountViewModel
import com.hanmaum.dn.mobile.features.profile.presentation.FaceIdSetupViewModel
import com.hanmaum.dn.mobile.features.profile.data.image.CoilProfileAvatarCache
import com.hanmaum.dn.mobile.features.profile.domain.ProfileAvatarCache
import com.hanmaum.dn.mobile.features.faithlife.data.repository.FaithLifeRepositoryImpl
import com.hanmaum.dn.mobile.features.faithlife.domain.repository.FaithLifeRepository
import com.hanmaum.dn.mobile.features.faithlife.presentation.FaithLifeViewModel
import com.hanmaum.dn.mobile.features.profile.presentation.ProfileViewModel
import org.koin.dsl.module
import org.koin.core.module.dsl.viewModel

val appModule = module {
    single<Settings> { Settings() }
    // Repositories
    single<AnnouncementRepository> { AnnouncementRepositoryImpl(get()) }
    single<ConsentRepository> {
        ConsentRepositoryImpl(get())
    }
    single { privacyPolicyLink(BuildKonfig.PRIVACY_POLICY_URL) }
    single<ConsentSessionRepository> {
        ConsentSessionRepositoryImpl(get(), get(), get(), get(), get(), get(), get(), get())
    }
    viewModel { ConsentViewModel(get(), get(), get(), get<ConsentRequiredSignal>().events) }
    single<AuthRepository> { AuthRepositoryImpl(get()) }
    single<CityLookupRepository> { CityLookupRepositoryImpl(get()) }
    single { MemberRepositoryImpl(get()) }
    single<MemberRepository> { get<MemberRepositoryImpl>() }
    single<ProfileDraftRepository> { get<MemberRepositoryImpl>() }
    single<AccountRepository> { get<MemberRepositoryImpl>() }
    single<LocalMemberData> { LocalMemberDataImpl(get(), get(), get()) }
    single<VerseRepository> { VerseRepositoryImpl(get(), get()) }
    single<VerseRecordRepository> { VerseRecordRepositoryImpl(get()) }
    single<BulletinRepository> { BulletinRepositoryImpl(get(), get(), get()) }
    viewModel { BulletinViewModel(get()) }
    single { ConsentRequiredSignal() }
    single { createHttpClient(get(), consentRequired = get()) } // Client
    single<TokenStorage> { TokenStorageImpl(get(), get()) }
    single { InstallationGuard(get(), get(), get(), get()) }
    single<LocaleRepository> { LocaleRepositoryImpl(Settings()) }
    viewModel { LanguageViewModel(get()) }
    single<ThemeRepository> { ThemeRepositoryImpl(Settings()) }
    single<LocationPreferences> { LocationPreferencesImpl(Settings()) }
    single<AuthPreferences> { AuthPreferencesImpl(Settings()) }
    // Carries a notification tap from the platform entry point to the NavHost;
    // a single instance because the tap can arrive before the graph exists.
    single { NotificationRouter() }
    single<AttendancePreferences> { AttendancePreferencesImpl(Settings()) }
    single<VersePreferences> { VersePreferencesImpl(Settings()) }

    //Splash VM
    viewModel { SplashViewModel(get(), get(), get(), get()) }


    // Home VM
    viewModel { HomeViewModel(repository = get(), notificationRepository = get(), memberRepository = get(), verseRepository = get(), verseRecordRepository = get(), versePreferences = get(), pushManager = get(), calendar = get()) }

    // Detail VM
    viewModel { (announcementId: String) ->
        AnnouncementDetailViewModel(
            announcementId = announcementId,
            repository = get(),
            readReceipts = get(),
        )
    }

    // Pending VM
    viewModel { PendingViewModel(get(), get()) }

    // List VM
    viewModel { AnnouncementListViewModel(get()) }

    // Register VM
    viewModel { RegisterViewModel(get(), get(), get(), get()) }

    // Login VM
    viewModel { LoginViewModel(get(), get(), get(), get(), get(), get()) }

    // Profile VM
    single<ProfileAvatarCache> { CoilProfileAvatarCache(get()) }
    single<FaithLifeRepository> { FaithLifeRepositoryImpl(get(), get(), get(), get()) }
    viewModel { FaithLifeViewModel(get()) }
    viewModel { ProfileViewModel(get(), get(), get(), get(), get(), get()) }
    viewModel { FaceIdSetupViewModel(get(), get(), get()) }
    viewModel { DeleteAccountViewModel(get(), get(), get()) }

    // Ministry
    single<MinistryRepository> { MinistryRepositoryImpl(get()) }
    viewModel { MinistryListViewModel(get()) }
    viewModel { (publicId: String) -> MinistryDetailViewModel(publicId, get()) }

    // Training (양육)
    single<TrainingRepository> { TrainingRepositoryImpl(get()) }
    viewModel { TrainingListViewModel(get()) }
    viewModel { MyApplicationsViewModel(get()) }
    viewModel { (publicId: String) -> TrainingDetailViewModel(publicId, get()) }

    // 단기 사역 (#327)
    single<ServeRepository> { ServeRepositoryImpl(get()) }
    viewModel { ServeListViewModel(get(), get()) }
    viewModel { (publicId: String) -> ServeDetailViewModel(publicId, get(), get(), get()) }

    // Attendance
    single<AttendanceRepository> { AttendanceRepositoryImpl(get()) }
    viewModel { AttendanceViewModel(get(), get(), get(), get(), get()) }
    viewModel { AttendanceHistoryViewModel(get()) }

    // Event RSVP
    single<EventRsvpRepository> { EventRsvpRepositoryImpl(get()) }
    single<EventRsvpPreferences> { EventRsvpPreferencesImpl(Settings()) }
    viewModel { EventRsvpViewModel(get(), get(), get()) }

    // Geofence
    single<ChurchLocationRepository> { ChurchLocationRepositoryImpl(get()) }
    single<CheckInReminderStore> { CheckInReminderStoreImpl(Settings()) }
    single { GeofenceCoordinator(get(), get(), get(), get(), get(), get(), get(), get()) }

    // FloorPlan
    single<FloorPlanRepository> { FloorPlanRepositoryImpl(get()) }
    viewModel { FloorPlanViewModel(get()) }

    // Album
    single<AlbumDetailRepository> { AlbumDetailRepositoryImpl(get()) }
    single<AlbumsRepository> { AlbumsRepositoryImpl(get()) }
    single<AlbumCacheRepository> { AlbumCacheRepositoryImpl(Settings()) }
    viewModel { AlbumsViewModel(get(), get(), get()) }
    viewModel { (pcloudCode: String, albumName: String) ->
        AlbumDetailViewModel(pcloudCode = pcloudCode, albumName = albumName, repository = get())
    }

    // Calendar
    single<CalendarRepository> { CalendarRepositoryImpl(get()) }
    viewModel { CalendarViewModel(get()) }

    // Notification
    single<NotificationRepository> { NotificationRepositoryImpl(get()) }
    // One instance: a receipt left by one screen is delivered by the next one that gets through.
    single { NotificationReadReceipts(get(), get()) }
    single<PushPreferences> { PushPreferencesImpl(Settings()) }
    single { NotificationPermissionPrompt(get()) }
    viewModel { NotificationListViewModel(get(), get(), get()) }
    viewModel { NotificationSettingsViewModel(get(), get(), get()) }
}
