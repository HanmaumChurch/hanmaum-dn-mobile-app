package com.hanmaum.dn.mobile.core.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import hanmaumdnapp.composeapp.generated.resources.Res
import hanmaumdnapp.composeapp.generated.resources.home_ministry
import org.jetbrains.compose.resources.painterResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.navigation.ProfileRoute
import com.hanmaum.dn.mobile.core.navigation.TopLevelDestination
import com.hanmaum.dn.mobile.core.navigation.isMenuPage
import com.hanmaum.dn.mobile.core.presentation.glass.GlassLevel
import com.hanmaum.dn.mobile.core.presentation.glass.dnGlass
import com.hanmaum.dn.mobile.core.presentation.theme.AppSpacing
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme
import com.hanmaum.dn.mobile.core.presentation.theme.typography

/**
 * The dock's geometry, in one place so screens can reserve exactly the space
 * it occupies instead of guessing at a magic number.
 */
object DnDock {
    internal val Shape = RoundedCornerShape(34.dp)

    /** Height of the pill itself. */
    val Height = 76.dp

    /** Gap between the pill and the bottom of the safe area. */
    val Gap = AppSpacing.sm

    /**
     * Space a scrolling screen must leave below its last item.
     *
     * Includes the platform navigation-bar inset, because the dock sits above
     * it: on a device with a home indicator or a three-button bar the dock is
     * pushed further up the screen, and a fixed reservation left the last row
     * of content underneath it.
     */
    @Composable
    fun contentInset(extra: Dp = 32.dp): Dp =
        Height + Gap + extra +
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
}

private fun Modifier.dockBounds() = this
    .fillMaxWidth()
    // The dock owns its own bottom spacing so it can sit above the
    // system navigation bar rather than underneath it.
    .navigationBarsPadding()
    .padding(bottom = DnDock.Gap)
    .padding(horizontal = 20.dp)

private fun Modifier.dockGlow(lime: Color) = drawWithCache {
    val glow = Brush.radialGradient(
        listOf(lime.copy(alpha = 0.18f), Color.Transparent),
        radius = size.width * 0.62f,
    )
    onDrawBehind {
        scale(1f, size.height * 1.65f / size.width) {
            drawCircle(glow, radius = size.width * 0.62f)
        }
    }
}

@Composable
internal fun ProfileDockShadow(modifier: Modifier = Modifier) {
    val shadow = Shadow(
        radius = 12.dp,
        offset = DpOffset(0.dp, 4.dp),
        color = Color.Black.copy(alpha = if (DnTheme.colors.isDark) 0.52f else 0.14f),
    )
    Spacer(modifier.dockBounds().height(DnDock.Height).dropShadow(DnDock.Shape, shadow))
}

/**
 * Floating dock: a rounded bar that hovers over the content rather than
 * sitting on a solid strip at the bottom. Content scrolls underneath it and
 * fades out through [DnScrollEdge] just before it reaches the bar.
 *
 * Icon over label, and the active state fills a pill *behind* the icon so
 * every tab keeps the same width — with the label inside the pill the active
 * tab grew and the others shifted on every switch.
 */
@Composable
fun BottomNavBar(
    currentDestination: NavDestination?,
    onDestinationSelected: (TopLevelDestination<*>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    val c = DnTheme.colors
    val shape = DnDock.Shape

    Row(
        modifier = modifier
            .dockBounds()
            .heightIn(min = DnDock.Height)
            // Profile draws a neutral shadow below its scroll content so it cannot tint Logout.
            .then(if (currentDestination?.hasRoute<ProfileRoute>() == true) Modifier else Modifier.dockGlow(c.lime))
            .clip(shape)
            .border(1.dp, Brush.verticalGradient(listOf(c.glassStroke, c.strokeStrong)), shape)
            .dnGlass(shape = shape, level = GlassLevel.Strong)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TopLevelDestination.all.forEach { dest ->
            val selected = currentDestination?.hasRoute(dest.routeClass) == true ||
                (dest == TopLevelDestination.Menu && currentDestination?.isMenuPage() == true)
            val label = when (dest) {
                is TopLevelDestination.Home -> strings.navHome
                is TopLevelDestination.News -> strings.navNews
                is TopLevelDestination.Calendar -> strings.navCalendar
                is TopLevelDestination.About -> strings.ministryAbout
                is TopLevelDestination.Menu -> strings.navMenu
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics { this.selected = selected }
                    .dnPressable(shape = RoundedCornerShape(20.dp), onClick = { onDestinationSelected(dest) })
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    Modifier
                        .size(width = 46.dp, height = 28.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) c.lime else Color.Transparent),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val tint = if (selected) c.onLime else c.textSecondary
                    val icon = dest.icon
                    if (icon == null) {
                        Icon(painterResource(Res.drawable.home_ministry), null, Modifier.size(21.dp), tint)
                    } else {
                        Icon(icon, null, Modifier.size(21.dp), tint)
                    }
                }
                Text(
                    text = label,
                    style = DnTheme.typography.label,
                    color = if (selected) c.limeInk else c.textSecondary,
                )
            }
        }
    }
}
