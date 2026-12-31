package com.hanmaum.dn.mobile.features.announcement.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.LocalPlatformContext
import coil3.compose.SubcomposeAsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.presentation.components.DnBackground
import com.hanmaum.dn.mobile.core.presentation.components.DnChip
import com.hanmaum.dn.mobile.core.presentation.components.DnDock
import com.hanmaum.dn.mobile.core.presentation.components.DnErrorState
import com.hanmaum.dn.mobile.core.presentation.components.DnGlows
import com.hanmaum.dn.mobile.core.presentation.components.DnImagePlaceholder
import com.hanmaum.dn.mobile.core.presentation.components.DnScrollEdge
import com.hanmaum.dn.mobile.core.presentation.components.DnTopBar
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import com.hanmaum.dn.mobile.core.presentation.theme.AppSpacing
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme
import com.hanmaum.dn.mobile.core.presentation.theme.typography
import com.hanmaum.dn.mobile.features.announcement.domain.model.Announcement
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AnnouncementListScreen(
    onBackClick: () -> Unit,
    onItemClick: (String) -> Unit,
) {
    val strings = LocalStrings.current
    val viewModel: AnnouncementListViewModel = koinViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val c = DnTheme.colors

    val categoryFilters = categoryFilters()
    var category by remember { mutableStateOf<String?>(null) }

    val filtered = remember(state.list, category) {
        category?.let { cat -> state.list.filter { it.category == cat } } ?: state.list
    }

    DnBackground(glows = DnGlows.information()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            DnTopBar(title = strings.navNews, onBack = onBackClick)

            Spacer(Modifier.height(10.dp))

            LazyRow(
                verticalAlignment = Alignment.CenterVertically,
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    DnChip(strings.newsAll, selected = category == null, onClick = { category = null })
                }
                items(categoryFilters, key = { it.first }) { (code, label) ->
                    CategoryLabel(code, label, selected = category == code, onClick = { category = code })
                }
            }

            Spacer(Modifier.height(16.dp))

            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    CircularProgressIndicator(color = c.lime)
                }

                state.error != null ->
                    DnErrorState(onRetry = viewModel::loadAll)

                filtered.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                    Text(strings.newsEmpty, style = DnTheme.typography.body, color = c.textSecondary)
                }

                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = DnDock.contentInset()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(filtered, key = { it.id }) { item ->
                        AnnouncementCard(item = item, onClick = { onItemClick(item.id) })
                    }
                }
            }
        }

        DnScrollEdge()
    }
}

@Composable
private fun categoryFilters(): List<Pair<String, String>> {
    val strings = LocalStrings.current
    return listOf(
        "NOTICE" to strings.categoryNotice,
        "MINISTRY" to strings.ministryDetailTitle,
        "EVENT" to strings.categoryEvent,
        "RELEASE_NOTE" to strings.categoryReleaseNote,
    )
}

/** Optional editorial image in the announcement detail. */
@Composable
internal fun AnnouncementImage(
    item: Announcement,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    label: String? = null,
    detail: Boolean = false,
) {
    val imageUrl = item.coverUrl(detail)
    if (imageUrl == null) {
        DnImagePlaceholder(modifier, cornerRadius = cornerRadius, label = label)
        return
    }
    val shape = RoundedCornerShape(cornerRadius)
    val request = ImageRequest.Builder(LocalPlatformContext.current)
        .data(imageUrl)
        .crossfade(180)
        .apply {
            // Decode for the actual detail width, including after a rotation.
            if (detail) precision(Precision.EXACT)
            item.coverCacheKey(detail)?.let {
                memoryCacheKey(item.coverMemoryKey(detail))
                diskCacheKey(it)
            }
        }
        .build()
    SubcomposeAsyncImage(
        model = request,
        contentDescription = label,
        contentScale = if (detail) ContentScale.FillWidth else ContentScale.Crop,
        loading = { AnnouncementImageState(detail, failed = false, showLabel = false) },
        error = { AnnouncementImageState(detail, failed = true, showLabel = label != null) },
        modifier = modifier
            .clip(shape)
            .background(DnTheme.colors.surface2, shape),
    )
}

internal val AnnouncementImageStripHeight = 120.dp

/** HDN-350: the parent supplies the clip and surface. Only a missing URL uses a dashed border. */
@Composable
private fun AnnouncementImageState(detail: Boolean, failed: Boolean, showLabel: Boolean) {
    val size = when {
        !detail -> Modifier.fillMaxSize()
        failed -> Modifier.fillMaxWidth().height(AnnouncementImageStripHeight)
        else -> Modifier.fillMaxWidth().aspectRatio(4f / 3f)
    }
    Box(size, contentAlignment = Alignment.Center) {
        if (failed) {
            val message = LocalStrings.current.announcementImageUnavailable
            val color = DnTheme.colors.textSecondary
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = DnIcons.Image,
                    contentDescription = if (showLabel) null else message,
                    tint = color,
                    modifier = Modifier.size(AppSpacing.lg),
                )
                if (showLabel) {
                    Text(message, style = DnTheme.typography.caption, color = color)
                }
            }
        }
    }
}
