package com.hanmaum.dn.mobile.features.floorplan.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.hanmaum.dn.mobile.core.i18n.AppStrings
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.presentation.components.DnTintedButton
import com.hanmaum.dn.mobile.core.presentation.components.dnPressable
import com.hanmaum.dn.mobile.core.presentation.theme.AppSpacing
import com.hanmaum.dn.mobile.core.presentation.theme.DnCardShape
import com.hanmaum.dn.mobile.core.presentation.theme.DnInnerShape
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme
import com.hanmaum.dn.mobile.core.presentation.theme.typography
import com.hanmaum.dn.mobile.features.floorplan.domain.model.GroupPlace
import com.hanmaum.dn.mobile.features.floorplan.domain.model.GroupRoom
import com.hanmaum.dn.mobile.features.floorplan.domain.model.GroupRooms
import com.hanmaum.dn.mobile.features.floorplan.domain.model.Room

/** Every 나눔 group with its floor and room for one Sunday (HDT-179). */
@Composable
internal fun GroupRoomList(state: GroupRoomsUiState, onRetry: () -> Unit, onShowOnMap: (GroupPlace) -> Unit) {
    val c = DnTheme.colors
    val strings = LocalStrings.current
    if (state is GroupRoomsUiState.Loaded) {
        Text(groupRoomsHeading(strings, state.rooms), style = DnTheme.typography.headline, color = c.textPrimary)
    }
    Column(Modifier.fillMaxWidth().background(c.surface, DnCardShape).padding(AppSpacing.sm)) {
        when {
            state is GroupRoomsUiState.Loading -> CircularProgressIndicator(
                Modifier.align(Alignment.CenterHorizontally).padding(AppSpacing.md),
                color = c.lime,
            )

            state is GroupRoomsUiState.Loaded && state.rooms.published ->
                state.rooms.groups.forEach { GroupRow(it, onShowOnMap) }

            else -> GroupRoomsNotice(state, onRetry, Modifier.fillMaxWidth().padding(AppSpacing.md))
        }
    }
}

@Composable
private fun GroupRow(group: GroupRoom, onShowOnMap: (GroupPlace) -> Unit) {
    val c = DnTheme.colors
    val place = group.place
    Row(
        Modifier.fillMaxWidth()
            .then(if (place != null) Modifier.dnPressable(shape = DnInnerShape) { onShowOnMap(place) } else Modifier)
            .heightIn(min = AppSpacing.lg * 2).padding(AppSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
    ) {
        Column(Modifier.weight(1f)) {
            group.division?.let { Text(it, style = DnTheme.typography.caption, color = c.textSecondary) }
            Text(group.name, style = DnTheme.typography.bodyStrong, color = c.textPrimary)
        }
        Text(
            placeLabel(LocalStrings.current, place),
            Modifier.weight(1f),
            style = DnTheme.typography.captionStrong,
            // Blue is the colour of places (DESIGN.md).
            color = if (place != null) c.blue else c.textSecondary,
            textAlign = TextAlign.End,
        )
    }
}

/** The groups meeting in [room], below its name on the map. */
@Composable
internal fun RoomGroups(room: Room, state: GroupRoomsUiState, onRetry: () -> Unit) {
    val c = DnTheme.colors
    val strings = LocalStrings.current
    when {
        state is GroupRoomsUiState.Loading -> Unit

        state is GroupRoomsUiState.Loaded && state.rooms.published -> {
            Text(groupRoomsHeading(strings, state.rooms), style = DnTheme.typography.caption, color = c.textSecondary)
            Text(roomGroupsLabel(strings, state.rooms, room.id), style = DnTheme.typography.captionStrong, color = c.textPrimary)
        }

        else -> GroupRoomsNotice(state, onRetry)
    }
}

/** Nothing published yet, or loading failed; only the second can be retried. */
@Composable
private fun GroupRoomsNotice(state: GroupRoomsUiState, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val c = DnTheme.colors
    val strings = LocalStrings.current
    val failed = state is GroupRoomsUiState.Failed
    Column(modifier, verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
        Text(
            if (failed) strings.groupRoomsFailed else strings.groupRoomsUnpublished,
            style = DnTheme.typography.caption,
            color = c.textSecondary,
        )
        if (failed) {
            DnTintedButton(strings.retry, onRetry, tint = c.textPrimary, container = c.surface2, showBorder = false)
        }
    }
}

internal fun groupRoomsHeading(strings: AppStrings, rooms: GroupRooms): String =
    strings.groupRoomsTitle(strings.rsvpDate(rooms.serviceDate, includeWeekday = true))

internal fun placeLabel(strings: AppStrings, place: GroupPlace?): String =
    if (place == null) strings.groupRoomsNone else "${place.floorName} · ${place.roomName}"

internal fun roomGroupsLabel(strings: AppStrings, rooms: GroupRooms, roomId: String): String =
    rooms.groupsIn(roomId).joinToString { it.name }.ifEmpty { strings.groupRoomsNone }
