package com.hanmaum.dn.mobile

import com.hanmaum.dn.mobile.core.presentation.LanguageSelectionScreen
import com.hanmaum.dn.mobile.core.presentation.LanguageViewModel
import org.koin.compose.viewmodel.koinViewModel
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavBackStackEntry
import com.hanmaum.dn.mobile.features.consent.presentation.ConsentViewModel
import com.hanmaum.dn.mobile.features.consent.presentation.ConsentPhase
import com.hanmaum.dn.mobile.features.consent.presentation.ConsentGate
import com.hanmaum.dn.mobile.core.domain.model.NavRoute
import androidx.compose.foundation.isSystemInDarkTheme
import com.hanmaum.dn.mobile.core.domain.model.ThemeMode
import com.hanmaum.dn.mobile.core.domain.repository.ThemeRepository
import com.hanmaum.dn.mobile.core.domain.repository.AuthPreferences
import com.hanmaum.dn.mobile.core.domain.repository.LocationPreferences
import com.hanmaum.dn.mobile.features.profile.presentation.DeleteAccountStep
import com.hanmaum.dn.mobile.features.profile.presentation.DeleteAccountViewModel
import com.hanmaum.dn.mobile.features.profile.presentation.SettingsScreen
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.hanmaum.dn.mobile.features.geofence.domain.GeofenceCoordinator
import com.hanmaum.dn.mobile.core.security.BiometricVault
import com.hanmaum.dn.mobile.core.i18n.appStringsFor
import com.hanmaum.dn.mobile.core.i18n.ProvideAppLanguage
import com.hanmaum.dn.mobile.core.navigation.*
import com.hanmaum.dn.mobile.core.notification.NotificationDestination
import com.hanmaum.dn.mobile.core.notification.NotificationRouter
import com.hanmaum.dn.mobile.core.notification.PendingTapAction
import com.hanmaum.dn.mobile.core.notification.pendingTapAction
import com.hanmaum.dn.mobile.core.notification.waitsForLogin
import com.hanmaum.dn.mobile.core.push.StartupNotificationPermission
import com.hanmaum.dn.mobile.core.presentation.components.BottomNavBar
import com.hanmaum.dn.mobile.features.events.presentation.EventRsvpHost
import com.hanmaum.dn.mobile.features.pending.screen.RejectedScreen
import com.hanmaum.dn.mobile.core.navigation.RejectedRoute
import com.hanmaum.dn.mobile.features.events.presentation.RsvpScreen
import com.hanmaum.dn.mobile.core.navigation.RsvpRoute
import com.hanmaum.dn.mobile.core.presentation.theme.AppTheme
import com.hanmaum.dn.mobile.features.notification.domain.repository.NotificationRepository
import com.hanmaum.dn.mobile.features.notification.presentation.NotificationErrorState
import com.hanmaum.dn.mobile.features.notification.presentation.NotificationError
import com.hanmaum.dn.mobile.features.notification.presentation.NotificationListScreen
import com.hanmaum.dn.mobile.features.announcement.presentation.AnnouncementDetailScreen
import com.hanmaum.dn.mobile.features.announcement.presentation.AnnouncementListScreen
import com.hanmaum.dn.mobile.features.announcement.presentation.HomeScreen
import com.hanmaum.dn.mobile.features.menu.presentation.MenuScreen
import com.hanmaum.dn.mobile.features.ministry.presentation.list.AboutScreen
import com.hanmaum.dn.mobile.features.ministry.presentation.list.MinistryListScreen
import com.hanmaum.dn.mobile.features.bulletin.presentation.BulletinScreen
import com.hanmaum.dn.mobile.core.navigation.BulletinRoute
import com.hanmaum.dn.mobile.features.album.presentation.AlbumDetailScreen
import com.hanmaum.dn.mobile.features.album.presentation.PhotoViewerScreen
import com.hanmaum.dn.mobile.features.album.presentation.albums.AlbumsScreen
import com.hanmaum.dn.mobile.features.calendar.presentation.CalendarScreen
import com.hanmaum.dn.mobile.features.community.presentation.CommunityStubScreen
import com.hanmaum.dn.mobile.features.attendance.presentation.AttendanceScreen
import com.hanmaum.dn.mobile.features.attendance.presentation.history.AttendanceHistoryScreen
import com.hanmaum.dn.mobile.features.floorplan.presentation.FloorPlanScreen
import com.hanmaum.dn.mobile.features.login.presentation.RegisterScreen
import com.hanmaum.dn.mobile.features.login.screen.LoginScreen
import com.hanmaum.dn.mobile.features.ministry.presentation.detail.MinistryDetailScreen
import com.hanmaum.dn.mobile.features.ministry.presentation.list.NurtureListScreen
import com.hanmaum.dn.mobile.features.ministry.presentation.list.ServeListScreen
import com.hanmaum.dn.mobile.features.serve.presentation.detail.ServeDetailScreen
import com.hanmaum.dn.mobile.features.training.presentation.detail.NurtureDetailScreen
import com.hanmaum.dn.mobile.features.training.presentation.myapplications.MyApplicationsScreen
import com.hanmaum.dn.mobile.features.pending.screen.PendingScreen
import com.hanmaum.dn.mobile.features.pending.screen.SplashScreen
import com.hanmaum.dn.mobile.features.faithlife.presentation.FaithLifeScreen
import com.hanmaum.dn.mobile.features.profile.presentation.ProfileScreen
import com.hanmaum.dn.mobile.features.profile.presentation.ProfileEditScreen
import com.hanmaum.dn.mobile.features.profile.presentation.ProfileViewModel
import org.koin.compose.KoinContext
import org.koin.compose.koinInject

@Composable
internal fun App(useAndroidMotion: Boolean = false) {
    KoinContext {
        // The one place the notification dialog is asked from, once per installation and
        // outside language selection, login and navigation, so no screen asks again (#338).
        // InstallationGuard.enforce() now runs in initKoin, before Compose exists (HDN-318).
        StartupNotificationPermission()

        val languageViewModel = koinViewModel<LanguageViewModel>()
        val languageState by languageViewModel.uiState.collectAsState()
        val locale = languageState.locale

        val themeRepo = koinInject<ThemeRepository>()
        var themeMode by remember { mutableStateOf(themeRepo.getThemeMode()) }
        val darkTheme = when (themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
        val strings = remember(locale) { appStringsFor(locale) }

        ProvideAppLanguage(strings) {
            AppTheme(darkTheme = darkTheme) {
            if (languageState.needsSelection) {
                Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                    LanguageSelectionScreen(languageViewModel::select)
                }
                return@AppTheme
            }
            val consentViewModel = koinViewModel<ConsentViewModel>()
            val consentState by consentViewModel.uiState.collectAsState()
            // Held here because deleting the account outlives the settings screen it starts on.
            val deleteAccountViewModel = koinViewModel<DeleteAccountViewModel>()
            val deleteAccountState by deleteAccountViewModel.uiState.collectAsState()
            val navController = rememberNavController()
            val onConsentSignedOut: () -> Unit = {
                // The consent gate may notice the missing session before the deletion has
                // finished signing out; whoever comes first shows the same notice.
                val notice = LoginRoute.NOTICE_ACCOUNT_DELETED
                    .takeIf { deleteAccountViewModel.uiState.value.isAccountGone }
                navController.navigate(LoginRoute(notice)) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            }
            LaunchedEffect(deleteAccountState.step) {
                if (deleteAccountState.step == DeleteAccountStep.DELETED &&
                    navController.currentDestination?.hasRoute(LoginRoute::class) != true
                ) {
                    onConsentSignedOut()
                }
            }
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination

            // Signed-out destinations are the one place the consent state is dropped, so every
            // way out of a session (profile logout, lock-screen logout, refusal) is covered.
            LaunchedEffect(currentDestination) {
                val signedOutScreen = currentDestination?.let {
                    it.hasRoute(SplashRoute::class) || it.hasRoute(LoginRoute::class) ||
                        it.hasRoute(RejectedRoute::class)
                } == true
                if (signedOutScreen) consentViewModel.reset()
                if (currentDestination?.hasRoute(LoginRoute::class) == false) deleteAccountViewModel.onLoginLeft()
            }

            // The geofence follows the consent state; no screen starts or stops it on its own.
            val geofence = koinInject<GeofenceCoordinator>()
            val locationAllowed by consentViewModel.locationAllowed.collectAsState()
            // While a session is still being checked nothing is decided yet: stopping here would
            // cancel the reminders of a member who opens the app at church.
            val isStarting = currentDestination == null || currentDestination.hasRoute(SplashRoute::class)
            val isMemberArea = !isStarting && !currentDestination.hasRoute(LoginRoute::class) &&
                !currentDestination.hasRoute(RejectedRoute::class) && !currentDestination.hasRoute(PendingRoute::class)
            val locationUndecided = isStarting || (isMemberArea && consentState.phase == ConsentPhase.LOADING)
            LaunchedEffect(locationAllowed, locationUndecided) {
                if (locationAllowed) geofence.initialize() else if (!locationUndecided) geofence.stop()
            }

            val currentTab = TopLevelDestination.of(currentDestination)
            val dockAllowed = consentState.phase == ConsentPhase.READY && consentViewModel.hasCurrentSession()

            // A notification tap has to be handled here rather than inside a
            // screen: it arrives whatever the member was last looking at, and a
            // collector inside HomeScreen only runs while Home is composed.
            val notificationRouter = koinInject<NotificationRouter>()
            val pendingTap by notificationRouter.pending.collectAsState()
            val isSessionReady = consentState.phase == ConsentPhase.READY && consentViewModel.hasCurrentSession()
            val isLogin = currentDestination?.hasRoute(LoginRoute::class) == true
            val notificationRepository = koinInject<NotificationRepository>()
            // Not the effect's own scope: consuming the tap restarts the effect.
            val tapScope = rememberCoroutineScope()
            LaunchedEffect(pendingTap, isStarting, isMemberArea, isSessionReady, isLogin) {
                val destination = pendingTap ?: return@LaunchedEffect
                when (pendingTapAction(isStarting, isMemberArea, isSessionReady, isLogin, destination.waitsForLogin)) {
                    PendingTapAction.Wait -> Unit
                    PendingTapAction.Drop -> notificationRouter.consume()
                    PendingTapAction.Open -> {
                        notificationRouter.consume()
                        when (destination) {
                            NotificationDestination.Attendance ->
                                navController.navigate(AttendanceRoute) { launchSingleTop = true }
                            NotificationDestination.Rsvp ->
                                navController.navigate(RsvpRoute) { launchSingleTop = true }
                            is NotificationDestination.ServeOpportunity -> {
                                destination.notificationPublicId?.let { id ->
                                    tapScope.launch { notificationRepository.markRead(id) }
                                }
                                val onServeDetail = navController.currentDestination
                                    ?.hasRoute(ServeDetailRoute::class) == true
                                navController.navigate(ServeDetailRoute(destination.publicId)) {
                                    // Replaced, not launchSingleTop: that would keep the open
                                    // detail's ViewModel and with it the other opportunity.
                                    if (onServeDetail) popUpTo<ServeDetailRoute> { inclusive = true }
                                }
                            }
                        }
                    }
                }
            }

            // The dock floats over the content instead of taking a strip at the
            // bottom, so screens scroll underneath it and fade out through the
            // scroll edge. That means a Box, not a Scaffold bottomBar.
            Box(modifier = Modifier.fillMaxSize()) {
                AppNavHost(navController, SplashRoute, useAndroidMotion) {
                    composable<SplashRoute> {
                        SplashScreen(
                            onNavigate = { route ->
                                val targetRoute: Any = when (route) {
                                    NavRoute.Home            -> HomeRoute
                                    NavRoute.Login           -> LoginRoute()
                                    NavRoute.PendingApproval -> PendingRoute
                                    NavRoute.Rejected        -> RejectedRoute
                                }
                                navController.navigate(targetRoute) {
                                    // Belt and braces: the splash reports its
                                    // destination once and clears it, but a second
                                    // report would stack a second copy of the same
                                    // screen — two login screens, one behind the
                                    // other (#213).
                                    launchSingleTop = true
                                    if (route == NavRoute.Rejected) {
                                        popUpTo(0) { inclusive = true }
                                    } else {
                                        popUpTo<SplashRoute> { inclusive = true }
                                    }
                                }
                            }
                        )
                    }

                    composable<LoginRoute> { backStackEntry ->
                        LoginScreen(
                            notice = backStackEntry.toRoute<LoginRoute>().notice,
                            onNavigateToHome = {
                                navController.navigate(HomeRoute) {
                                    popUpTo<LoginRoute> { inclusive = true }
                                }
                            },
                            onNavigateToPending = {
                                navController.navigate(PendingRoute) {
                                    popUpTo<LoginRoute> { inclusive = true }
                                }
                            },
                            onNavigateToRejected = {
                                // popUpTo(0): the whole back stack goes, so there is
                                // nothing behind this screen to return to.
                                navController.navigate(RejectedRoute) {
                                    popUpTo(0) { inclusive = true }
                                }
                            },
                            onRegisterClick = { navController.navigate(RegisterRoute) },
                        )
                    }

                    composable<RegisterRoute> {
                        RegisterScreen(
                            onBackClick = { navController.popBackStack() },
                            onRegistered = { destination, notice ->
                                val target = when (destination) {
                                    NavRoute.Home -> HomeRoute
                                    NavRoute.Rejected -> RejectedRoute
                                    NavRoute.Login -> LoginRoute(notice)
                                    NavRoute.PendingApproval -> PendingRoute
                                }
                                navController.navigate(target) {
                                    // Registration is done either way, so the
                                    // form does not stay on the stack for a
                                    // back gesture to return to and resubmit.
                                    popUpTo<RegisterRoute> { inclusive = true }
                                }
                            },
                        )
                    }

                    // No back handler and no way out: the screen is the end of the
                    // road for a refused member, by design.
                    composable<RejectedRoute> { RejectedScreen() }

                    consentProtectedComposable<PendingRoute>(consentViewModel, onConsentSignedOut, activeDestination = false) {
                        PendingScreen(
                            onNavigateToHome = {
                                navController.navigate(HomeRoute) {
                                    popUpTo<PendingRoute> { inclusive = true }
                                }
                            },
                            onNavigateToLogin = {
                                navController.navigate(LoginRoute()) {
                                    launchSingleTop = true
                                    popUpTo(0) { inclusive = true }
                                }
                            },
                            onNavigateToRejected = {
                                // popUpTo(0): the whole back stack goes, so there is
                                // nothing behind this screen to return to.
                                navController.navigate(RejectedRoute) {
                                    popUpTo(0) { inclusive = true }
                                }
                            },
                        )
                    }

                    consentProtectedComposable<HomeRoute>(consentViewModel, onConsentSignedOut) {
                        HomeScreen(
                            onAnnouncementClick = { id ->
                                navController.navigate(AnnouncementDetailRoute(id = id))
                            },
                            onViewAllClick = { navController.navigate(AnnouncementListRoute) },
                            onProfileClick = { navController.navigate(ProfileRoute) },
                            onNotificationsClick = { navController.navigate(NotificationsRoute) },
                            onBulletinClick = { date -> navController.navigate(BulletinRoute(date.toString())) },
                        )
                    }

                    consentProtectedComposable<MenuRoute>(consentViewModel, onConsentSignedOut) {
                        MenuScreen(
                            onClose = { navController.popBackStack() },
                            onOpen = { destination ->
                                if (destination == HomeRoute) {
                                    navController.popBackStack<HomeRoute>(inclusive = false)
                                } else {
                                    navController.navigate(destination) { launchSingleTop = true }
                                }
                            },
                        )
                    }

                    consentProtectedComposable<AboutRoute>(consentViewModel, onConsentSignedOut) {
                        AboutScreen(
                            onBack = { navController.popBackStack() },
                            onMinistries = { navController.navigate(MinistryListRoute) },
                        )
                    }

                    consentProtectedComposable<MinistryListRoute>(consentViewModel, onConsentSignedOut) {
                        MinistryListScreen(
                            onBack = { navController.popBackStack() },
                            onOpen = { id -> navController.navigate(MinistryDetailRoute(id)) },
                        )
                    }

                    consentProtectedComposable<BulletinRoute>(consentViewModel, onConsentSignedOut) { entry ->
                        val date = entry.toRoute<BulletinRoute>().date?.let { kotlinx.datetime.LocalDate.parse(it) }
                        BulletinScreen(onBack = { navController.popBackStack() }, serviceDate = date)
                    }

                    consentProtectedComposable<SettingsRoute>(consentViewModel, onConsentSignedOut) {
                        val authPrefs = koinInject<AuthPreferences>()
                        val locationPrefs = koinInject<LocationPreferences>()
                        val vault = koinInject<BiometricVault>()
                        val scope = rememberCoroutineScope()
                        var keepSignedIn by remember { mutableStateOf(authPrefs.isKeepSignedInEnabled()) }
                        var locationEnabled by remember { mutableStateOf(locationPrefs.isSharingEnabled()) }

                        SettingsScreen(
                            onBack = { navController.popBackStack() },
                            consentViewModel = consentViewModel,
                            deleteAccountViewModel = deleteAccountViewModel,
                            currentTheme = themeMode,
                            onThemeChange = { mode ->
                                themeRepo.setThemeMode(mode)
                                themeMode = mode
                            },
                            currentLocale = locale,
                            onLocaleChange = languageViewModel::select,
                            keepSignedIn = keepSignedIn,
                            onKeepSignedInChange = { value ->
                                authPrefs.setKeepSignedInEnabled(value)
                                keepSignedIn = value
                                // Turning it off also clears the biometric flag (see
                                // AuthPreferencesImpl); the Face ID row re-reads it.
                                // Nothing may stay behind that could sign someone in.
                                if (!value) vault.clear()
                            },
                            locationEnabled = locationEnabled,
                            onLocationChange = { value ->
                                locationPrefs.setSharingEnabled(value)
                                locationPrefs.setPromptDismissed(true)
                                locationEnabled = value
                                // Register or tear down the OS geofence right away
                                // rather than waiting for the next cold start.
                                if (value) scope.launch { geofence.initialize() } else scope.launch { geofence.stop() }
                            },
                        )
                    }

                    consentProtectedComposable<NotificationsRoute>(
                        consentViewModel, onConsentSignedOut,
                    ) {
                        // main's list screen, not the v2 redesign: it carries
                        // swipe-to-delete and clear-all, which the redesign
                        // never had. Restyling it is tracked separately.
                        NotificationListScreen(
                            onBack = { navController.popBackStack() },
                            onOpenAnnouncement = { id ->
                                navController.navigate(AnnouncementDetailRoute(id, fromNotifications = true))
                            },
                            onOpenServeOpportunity = { id -> navController.navigate(ServeDetailRoute(id)) },
                        )
                    }

                    consentProtectedComposable<AnnouncementDetailRoute>(
                        consentViewModel, onConsentSignedOut,
                    ) { backStackEntry ->
                        val route: AnnouncementDetailRoute = backStackEntry.toRoute()
                        AnnouncementDetailScreen(
                            announcementId = route.id,
                            onShowList = {
                                // Replace a stale feed as well as the missing detail.
                                val fromList = navController.previousBackStackEntry
                                    ?.destination?.hasRoute(AnnouncementListRoute::class) == true
                                navController.navigate(AnnouncementListRoute) {
                                    if (fromList) {
                                        popUpTo<AnnouncementListRoute> { inclusive = true }
                                    } else {
                                        popUpTo<AnnouncementDetailRoute> { inclusive = true }
                                    }
                                }
                            },
                            errorContent = if (route.fromNotifications) {
                                { gone, action ->
                                    NotificationErrorState(
                                        if (gone) NotificationError.Unavailable else NotificationError.Load,
                                        action,
                                    )
                                }
                            } else null,
                            onBackClick    = { navController.popBackStack() },
                        )
                    }

                    consentProtectedComposable<AnnouncementListRoute>(consentViewModel, onConsentSignedOut) {
                        AnnouncementListScreen(
                            onBackClick = { navController.popBackStack() },
                            onItemClick = { id ->
                                navController.navigate(AnnouncementDetailRoute(id = id))
                            },
                        )
                    }

                    consentProtectedComposable<FaithLifeRoute>(consentViewModel, onConsentSignedOut) {
                        FaithLifeScreen(onBack = { navController.popBackStack() })
                    }

                    consentProtectedComposable<ProfileRoute>(consentViewModel, onConsentSignedOut) {
                        ProfileScreen(
                            onLogout = {
                                navController.navigate(LoginRoute()) {
                                    popUpTo(0) { inclusive = true }
                                }
                            },
                            onBack = { navController.popBackStack() },
                            onEdit = { navController.navigate(ProfileEditRoute) { launchSingleTop = true } },
                            onFaithLife = { navController.navigate(FaithLifeRoute) },
                            onMyApplications = { navController.navigate(MyApplicationsRoute) },
                        )
                    }

                    consentProtectedComposable<ProfileEditRoute>(consentViewModel, onConsentSignedOut) { entry ->
                        val profile = remember(entry) { navController.getBackStackEntry(ProfileRoute) }
                        ProfileEditScreen(
                            viewModel = koinViewModel<ProfileViewModel>(viewModelStoreOwner = profile),
                            onBack = { if (navController.currentBackStackEntry == entry) navController.popBackStack() },
                        )
                    }

                    consentProtectedComposable<NurtureListRoute>(consentViewModel, onConsentSignedOut) {
                        NurtureListScreen(
                            onBack = { navController.popBackStack() },
                            onOpen = { id -> navController.navigate(NurtureDetailRoute(id)) },
                        )
                    }

                    consentProtectedComposable<ServeListRoute>(consentViewModel, onConsentSignedOut) {
                        ServeListScreen(
                            onBack = { navController.popBackStack() },
                            onOpen = { id -> navController.navigate(ServeDetailRoute(id)) },
                            // popUpTo(0): a PENDING member has no Home to go back to.
                            onNavigateToPending = {
                                navController.navigate(PendingRoute) {
                                    popUpTo(0) { inclusive = true }
                                }
                            },
                        )
                    }

                    consentProtectedComposable<ServeDetailRoute>(consentViewModel, onConsentSignedOut) { backStackEntry ->
                        val route: ServeDetailRoute = backStackEntry.toRoute()
                        ServeDetailScreen(
                            publicId = route.publicId,
                            onBackClick = { navController.popBackStack() },
                            onShowList = {
                                // Opened from a notification, the list is not behind this screen.
                                val fromList = navController.previousBackStackEntry
                                    ?.destination?.hasRoute(ServeListRoute::class) == true
                                if (fromList) {
                                    navController.popBackStack()
                                } else {
                                    navController.navigate(ServeListRoute) {
                                        popUpTo<ServeDetailRoute> { inclusive = true }
                                    }
                                }
                            },
                            onNavigateToPending = {
                                navController.navigate(PendingRoute) {
                                    popUpTo(0) { inclusive = true }
                                }
                            },
                        )
                    }

                    consentProtectedComposable<MinistryDetailRoute>(consentViewModel, onConsentSignedOut) { backStackEntry ->
                        val route: MinistryDetailRoute = backStackEntry.toRoute()
                        MinistryDetailScreen(
                            publicId    = route.publicId,
                            onBackClick = { navController.popBackStack() },
                        )
                    }

                    consentProtectedComposable<NurtureDetailRoute>(consentViewModel, onConsentSignedOut) { backStackEntry ->
                        val route: NurtureDetailRoute = backStackEntry.toRoute()
                        NurtureDetailScreen(
                            publicId = route.publicId,
                            onBackClick = { navController.popBackStack() },
                        )
                    }

                    consentProtectedComposable<MyApplicationsRoute>(consentViewModel, onConsentSignedOut) {
                        MyApplicationsScreen(
                            onBackClick = { navController.popBackStack() },
                            onApplicationClick = { publicId ->
                                navController.navigate(NurtureDetailRoute(publicId = publicId))
                            },
                        )
                    }

                    consentProtectedComposable<CommunityRoute>(consentViewModel, onConsentSignedOut) {
                        CommunityStubScreen(onBackClick = { navController.popBackStack() })
                    }

                    consentProtectedComposable<FloorPlanRoute>(consentViewModel, onConsentSignedOut) {
                        FloorPlanScreen(
                            onBackClick = { navController.popBackStack() },
                        )
                    }

                    consentProtectedComposable<AttendanceRoute>(consentViewModel, onConsentSignedOut) {
                        AttendanceScreen(
                            onBackClick = { navController.popBackStack() },
                            onRsvpClick = { navController.navigate(RsvpRoute) },
                            onHistoryClick = { navController.navigate(AttendanceHistoryRoute) },
                            // popUpTo(0): a PENDING member has no Home to go back to.
                            onNavigateToPending = {
                                navController.navigate(PendingRoute) {
                                    popUpTo(0) { inclusive = true }
                                }
                            },
                        )
                    }
                    consentProtectedComposable<AttendanceHistoryRoute>(consentViewModel, onConsentSignedOut) {
                        AttendanceHistoryScreen(onBackClick = { navController.popBackStack() })
                    }

                    consentProtectedComposable<RsvpRoute>(consentViewModel, onConsentSignedOut) {
                        RsvpScreen(onBackClick = { navController.popBackStack() })
                    }

                    consentProtectedComposable<AlbumsRoute>(consentViewModel, onConsentSignedOut) {
                        AlbumsScreen(
                            onBackClick = { navController.popBackStack() },
                            onAlbumClick = { pcloudCode, albumName ->
                                navController.navigate(AlbumDetailRoute(pcloudCode = pcloudCode, albumName = albumName))
                            }
                        )
                    }

                    consentProtectedComposable<AlbumDetailRoute>(consentViewModel, onConsentSignedOut) { backStackEntry ->
                        val route: AlbumDetailRoute = backStackEntry.toRoute()
                        AlbumDetailScreen(
                            pcloudCode = route.pcloudCode,
                            albumName = route.albumName,
                            onPhotoClick = { url -> navController.navigate(PhotoViewerRoute(photoUrl = url)) },
                            onBackClick = { navController.popBackStack() },
                        )
                    }

                    consentProtectedComposable<PhotoViewerRoute>(consentViewModel, onConsentSignedOut) { backStackEntry ->
                        val route: PhotoViewerRoute = backStackEntry.toRoute()
                        PhotoViewerScreen(photoUrl = route.photoUrl, onBackClick = { navController.popBackStack() })
                    }

                    consentProtectedComposable<CalendarRoute>(consentViewModel, onConsentSignedOut) { CalendarScreen(onBackClick = { navController.popBackStack() }) }
                }

                // Stays composed on subpages so it can fade both ways, never across sign-out.
                if (dockAllowed) {
                    BottomNavBar(
                        currentTab = currentTab,
                        onDestinationSelected = { dest ->
                            val previous = TopLevelDestination.of(navController.previousBackStackEntry?.destination)
                            when (val action = dockAction(currentTab, previous, dest)) {
                                DockAction.Stay -> Unit
                                DockAction.Pop -> navController.popBackStack()
                                DockAction.Push, DockAction.Switch -> navController.navigate(dest.routeInstance) {
                                    if (action == DockAction.Switch) popUpTo<HomeRoute>()
                                    launchSingleTop = true
                                }
                            }
                        },
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )

                    // Sits over the whole graph, not inside a screen: the sheet
                    // has to be able to appear whatever the member is looking at.
                    if (currentTab != null) EventRsvpHost()
                }
            }
            }
        } // CompositionLocalProvider
    }
}

/** Every member-content destination uses the session gate, including restored routes and push targets. */
private inline fun <reified T : Any> NavGraphBuilder.consentProtectedComposable(
    viewModel: ConsentViewModel,
    noinline onSignedOut: () -> Unit,
    activeDestination: Boolean = true,
    crossinline content: @Composable (NavBackStackEntry) -> Unit,
) {
    composable<T> { entry ->
        ConsentGate(viewModel, activeDestination, onSignedOut) { content(entry) }
    }
}
