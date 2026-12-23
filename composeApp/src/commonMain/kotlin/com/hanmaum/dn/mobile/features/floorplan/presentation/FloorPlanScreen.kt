package com.hanmaum.dn.mobile.features.floorplan.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.presentation.components.DnBackground
import com.hanmaum.dn.mobile.core.presentation.components.DnErrorState
import com.hanmaum.dn.mobile.core.presentation.components.DnGlassIconButton
import com.hanmaum.dn.mobile.core.presentation.components.DnGlows
import com.hanmaum.dn.mobile.core.presentation.components.DnSegmented
import com.hanmaum.dn.mobile.core.presentation.components.DnTopBar
import com.hanmaum.dn.mobile.core.presentation.components.dnPressable
import com.hanmaum.dn.mobile.core.presentation.components.pageBottomInset
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import com.hanmaum.dn.mobile.core.presentation.theme.AppSpacing
import com.hanmaum.dn.mobile.core.presentation.theme.DnCardShape
import com.hanmaum.dn.mobile.core.presentation.theme.DnInnerShape
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme
import com.hanmaum.dn.mobile.core.presentation.theme.typography
import com.hanmaum.dn.mobile.features.floorplan.domain.model.Point
import com.hanmaum.dn.mobile.features.floorplan.domain.model.hitTest
import com.hanmaum.dn.mobile.features.floorplan.domain.model.Room
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun FloorPlanScreen(onBackClick: () -> Unit) {
    val viewModel: FloorPlanViewModel = koinViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalStrings.current
    val c = DnTheme.colors

    var listOnly by rememberSaveable { mutableStateOf(false) }

    DnBackground(glows = DnGlows.information()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            DnTopBar(
                title = strings.floorPlanTitle,
                onBack = onBackClick,
                actionText = if (listOnly) strings.mapView else strings.list,
                onAction = if (uiState is FloorPlanUiState.Success) ({ listOnly = !listOnly }) else null,
            )

            when (val state = uiState) {
                is FloorPlanUiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = c.lime)
                }

                is FloorPlanUiState.Error ->
                    DnErrorState(onRetry = viewModel::loadFloors)

                is FloorPlanUiState.Success -> {
                    Column(
                        Modifier.fillMaxSize().padding(horizontal = AppSpacing.md)
                            .padding(bottom = pageBottomInset()),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
                    ) {
                        // The list covers every floor, so the switch belongs to the map only.
                        if (!listOnly) DnSegmented(
                            options = state.floors.map { it.name },
                            selectedIndex = state.floors.indexOf(state.selectedFloor),
                            onSelect = { index ->
                                val floor = state.floors[index]
                                if (floor != state.selectedFloor) viewModel.selectFloor(floor)
                            },
                            track = c.surface,
                        )
                        key(state.selectedFloor.id, listOnly) {
                            Column(
                                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
                            ) {
                                if (listOnly) {
                                    GroupRoomList(state.groupRooms, viewModel::loadGroupRooms) { place ->
                                        viewModel.showOnMap(place)
                                        listOnly = false
                                    }
                                } else {
                                    FloorCanvas(
                                        rooms = state.rooms,
                                        selectedRoom = state.selectedRoom,
                                        onRoomTap = viewModel::selectRoom,
                                        onEmptyTap = viewModel::clearSelectedRoom,
                                        modifier = Modifier.fillMaxWidth()
                                            .clip(DnCardShape).background(c.surface),
                                    )
                                    Text(strings.findRoom, style = DnTheme.typography.headline, color = c.textPrimary)
                                    RoomDirectory(state.rooms, state.selectedRoom, viewModel::selectRoom)
                                }
                            }
                        }
                        state.selectedRoom?.takeIf { !listOnly }?.let { room ->
                            Row(
                                Modifier.fillMaxWidth().background(c.surface, DnCardShape)
                                    .padding(AppSpacing.md),
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                            ) {
                                val detailScroll = key(room.id) { rememberScrollState() }
                                Column(
                                    Modifier.weight(1f).heightIn(max = AppSpacing.bottomNav * 2)
                                        .verticalScroll(detailScroll)
                                ) {
                                    Text(room.name, style = DnTheme.typography.bodyStrong, color = c.textPrimary)
                                    if (room.description.isNotBlank()) {
                                        Text(room.description, style = DnTheme.typography.caption, color = c.textSecondary)
                                    }
                                    RoomGroups(room, state.groupRooms, viewModel::loadGroupRooms)
                                }
                                DnGlassIconButton(DnIcons.X, strings.closeRoom, viewModel::clearSelectedRoom)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoomDirectory(rooms: List<Room>, selectedRoom: Room?, onSelect: (Room) -> Unit) {
    val c = DnTheme.colors
    val columns = if (LocalDensity.current.fontScale > 1.3f) 1 else 2
    val rows = remember(rooms, columns) {
        directoryRooms(rooms).chunked(columns)
    }
    Column(Modifier.fillMaxWidth().background(c.surface, DnCardShape).padding(AppSpacing.sm)) {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { room ->
                    val active = room.id == selectedRoom?.id
                    val (number, name) = remember(room.name) { splitRoomName(room.name) }
                    Row(
                        Modifier.weight(1f).semantics { selected = active }
                            .dnPressable(shape = DnInnerShape, onClick = { onSelect(room) })
                            .then(if (active) Modifier.background(c.limeDim, DnInnerShape) else Modifier)
                            .heightIn(min = AppSpacing.lg * 2).padding(AppSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                    ) {
                        if (number != null) {
                            Text(number, Modifier.background(c.surface2, DnInnerShape).padding(AppSpacing.xs),
                                style = DnTheme.typography.label, color = c.textSecondary)
                        } else if (isStaircase(name)) {
                            Icon(DnIcons.MapPin, null, Modifier.size(AppSpacing.md), tint = c.textSecondary)
                        }
                        Text(name, style = DnTheme.typography.captionStrong,
                            color = if (active) c.limeInk else c.textPrimary)
                    }
                }
                if (row.size < columns) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun FloorCanvas(
    rooms: List<Room>,
    selectedRoom: Room?,
    onRoomTap: (Room) -> Unit,
    onEmptyTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = DnTheme.colors
    val labelStyle = DnTheme.typography.label
    val measurer = rememberTextMeasurer()
    val localDensity = LocalDensity.current
    val labels = remember(rooms, labelStyle, measurer) {
        rooms.map { room ->
            mapLabel(room.name)?.let { measurer.measure(it, style = labelStyle, softWrap = false) }
        }
    }

    BoxWithConstraints(modifier) {
        // Preserve the plan's proportions and tap coordinates as system text grows.
        val planWidth = remember(rooms, labels, maxWidth, localDensity) {
            with(localDensity) {
                val inset = AppSpacing.xs.toPx() / 2
                val required = rooms.indices.maxOfOrNull { index ->
                    val size = labels[index]?.size ?: return@maxOfOrNull 0f
                    requiredPlanWidth(rooms[index].points, size.width + inset, size.height + inset)
                } ?: 0f
                // A malformed sliver must not create an unbounded scroll surface.
                required.toDp().coerceIn(maxWidth, maxWidth * 3)
            }
        }
        Box(Modifier.horizontalScroll(rememberScrollState())) {
            Canvas(
                Modifier.width(planWidth).aspectRatio(PlanAspectRatio)
                    .pointerInput(rooms) {
                        detectTapGestures { tap ->
                            val point = Point(tap.x / size.width, tap.y / size.height)
                            val hit = rooms.firstOrNull { it.points.hitTest(point) }
                            if (hit != null) onRoomTap(hit) else onEmptyTap()
                        }
                    }
            ) {
                rooms.forEachIndexed { index, room ->
                    val path = Path()
                    room.points.forEachIndexed { i, point ->
                        val x = point.x * size.width
                        val y = point.y * size.height
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                    val bounds = path.getBounds()
                    if (bounds.isEmpty) return@forEachIndexed
                    val selected = room.id == selectedRoom?.id
                    drawPath(path, color = if (selected) c.lime else c.surface2)
                    drawPath(path, color = c.surface, style = Stroke(width = 2 * density))
                    val ink = if (selected) c.onLime else c.textPrimary
                    val label = labels[index]
                    if (label != null) {
                        val offset = Offset(label.size.width / 2f, label.size.height / 2f)
                        drawText(label, color = ink, topLeft = bounds.center - offset)
                    } else {
                        // The narrow staircase uses treads instead of a text label.
                        for (step in 1..4) {
                            val y = bounds.top + bounds.height * step / 5
                            drawLine(ink, Offset(bounds.left, y), Offset(bounds.right, y), density)
                        }
                    }
                }
            }
        }
    }
}
