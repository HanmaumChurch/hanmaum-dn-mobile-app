package com.hanmaum.dn.mobile.features.menu.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.hanmaum.dn.mobile.core.i18n.AppStrings
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.navigation.*
import com.hanmaum.dn.mobile.core.presentation.components.*
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import com.hanmaum.dn.mobile.core.presentation.theme.*
import hanmaumdnapp.composeapp.generated.resources.Res
import hanmaumdnapp.composeapp.generated.resources.home_ministry
import hanmaumdnapp.composeapp.generated.resources.menu_heart
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

internal data class MenuItem(
    val label: String,
    val route: Any,
    val icon: ImageVector? = null,
    val artwork: DrawableResource? = null,
)

internal data class MenuGroup(val title: String, val items: List<MenuItem>)

internal fun menuGroups(s: AppStrings) = listOf(
    MenuGroup(s.menuWorship, listOf(
        MenuItem(s.verseTodayTitle, HomeRoute, DnIcons.Book),
        MenuItem(s.verseWeeklyTitle, HomeRoute, DnIcons.Sparkle),
        MenuItem(s.bulletin.title, BulletinRoute(), DnIcons.News),
        MenuItem(s.menuAttendance, AttendanceRoute, DnIcons.UserCheck),
    )),
    MenuGroup(s.menuCommunity, listOf(
        MenuItem(s.navNews, AnnouncementListRoute, DnIcons.News),
        MenuItem(s.navCalendar, CalendarRoute, DnIcons.Calendar),
        MenuItem(s.ministryAbout, AboutRoute, artwork = Res.drawable.home_ministry),
        MenuItem(s.serveTitle, ServeListRoute, DnIcons.Users),
    )),
    MenuGroup(s.menuMore, listOf(
        MenuItem(s.nurtureTitle, NurtureListRoute, artwork = Res.drawable.menu_heart),
        MenuItem(s.floorPlanTitle, FloorPlanRoute, DnIcons.MapPin),
        MenuItem(s.notifications, NotificationsRoute, DnIcons.Bell),
        MenuItem(s.navProfile, ProfileRoute, DnIcons.User),
        MenuItem(s.menuFaithLife, FaithLifeRoute, DnIcons.BarChart),
        MenuItem(s.menuApplications, MyApplicationsRoute, DnIcons.ListBulleted),
        MenuItem(s.rsvpSheetTitle, RsvpRoute, DnIcons.Calendar),
        MenuItem(s.settingsTitle, SettingsRoute, DnIcons.Settings),
    )),
)

@Composable
internal fun MenuScreen(onClose: () -> Unit, onOpen: (Any) -> Unit) {
    val s = LocalStrings.current
    val c = DnTheme.colors
    val groups = remember(s) { menuGroups(s) }
    // The full-screen directory has a left-aligned display title and a trailing close action.
    DnBackground(glows = DnGlows.action()) {
        Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = AppSpacing.md)) {
            Row(
                Modifier.fillMaxWidth().padding(start = AppSpacing.sm, top = AppSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(s.menuTitle, Modifier.weight(1f), style = DnTheme.typography.display, color = c.textPrimary)
                Box(Modifier.size(AppSize.touchTarget).dnPressable(shape = DnPillShape, onClick = onClose),
                    contentAlignment = Alignment.Center) {
                    Icon(DnIcons.X, s.back, tint = c.textPrimary, modifier = Modifier.size(AppSpacing.lg))
                }
            }
            groups.forEachIndexed { index, group ->
                Spacer(Modifier.height(if (index == 0) AppSpacing.xl + AppSpacing.md else AppSpacing.xl))
                Text(group.title, Modifier.padding(start = AppSpacing.sm).semantics { heading() },
                    style = DnTheme.typography.headline, color = c.textPrimary)
                Spacer(Modifier.height(AppSpacing.md))
                val tint = when (index) {
                    0 -> c.amber
                    1 -> c.blue
                    else -> c.textSecondary
                }
                group.items.chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { item ->
                            MenuTile(item, tint, Modifier.weight(1f)) { onOpen(item.route) }
                        }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            Spacer(Modifier.height(DnDock.contentInset()))
        }
        DnScrollEdge()
    }
}

@Composable
private fun MenuTile(item: MenuItem, tint: Color, modifier: Modifier, onClick: () -> Unit) {
    val c = DnTheme.colors
    Column(
        modifier.dnPressable(shape = DnInnerShape, onClick = onClick).padding(bottom = AppSpacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
    ) {
        Box(Modifier.size(AppSize.menuTile).background(c.surface2, HomeLayout.card), Alignment.Center) {
            val size = Modifier.size(AppSpacing.lg)
            if (item.icon != null) Icon(item.icon, null, size, tint)
            else Icon(painterResource(requireNotNull(item.artwork)), null, size, tint)
        }
        Text(item.label, style = DnTheme.typography.captionStrong, color = c.textPrimary, textAlign = TextAlign.Center)
    }
}
