package com.hanmaum.dn.mobile.features.profile.presentation

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.presentation.components.*
import com.hanmaum.dn.mobile.core.presentation.theme.*
import com.hanmaum.dn.mobile.features.member.domain.model.PreparedProfileImage
import com.hanmaum.dn.mobile.features.profile.data.image.ProfileImageLoader
import com.hanmaum.dn.mobile.features.profile.domain.PhotoCrop

/** Modal so system back closes the editor without losing the underlying contact form. */
@Composable
internal fun ProfileCropEditor(
    crop: PhotoCrop,
    image: PreparedProfileImage,
    activity: AvatarActivity,
    loader: ProfileImageLoader,
    viewModel: ProfileViewModel,
) {
    val strings = LocalStrings.current
    val colors = DnTheme.colors
    val busy = activity.isBusy
    val context = LocalPlatformContext.current
    val request = remember(context, image) {
        ImageRequest.Builder(context).data(image.preview)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .diskCachePolicy(CachePolicy.DISABLED)
            .build()
    }
    var ready by remember(request) { mutableStateOf(false) }
    var unreadable by remember(request) { mutableStateOf(false) }
    Dialog(
        onDismissRequest = viewModel::discardCrop,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        DnBackground(glows = DnGlows.action()) {
            Column(
                Modifier.fillMaxSize().safeDrawingPadding().padding(AppSpacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            ) {
                DnTopBar(title = strings.profileCropTitle, onBack = viewModel::discardCrop)
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.aspectRatio(1f).clip(DnPillShape)
                            .pointerInput(image, ready, busy) {
                                if (!ready || busy) return@pointerInput
                                detectTransformGestures { centroid, pan, zoom, _ ->
                                    val edge = size.width.toFloat()
                                    viewModel.adjustCrop(
                                        centroid.x / edge - 0.5f, centroid.y / edge - 0.5f,
                                        pan.x / edge, pan.y / edge, zoom,
                                    )
                                }
                            },
                    ) {
                        val square = crop.square()
                        AsyncImage(
                            model = request,
                            imageLoader = loader.imageLoader,
                            contentDescription = strings.profilePhoto,
                            contentScale = ContentScale.FillBounds,
                            onSuccess = { ready = true },
                            onError = { unreadable = true },
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                // Undo FillBounds and map the requested source square to the viewport.
                                transformOrigin = TransformOrigin(0f, 0f)
                                scaleX = crop.width.toFloat() / square.size
                                scaleY = crop.height.toFloat() / square.size
                                translationX = -square.left * size.width / square.size
                                translationY = -square.top * size.height / square.size
                            },
                        )
                    }
                    if (busy || (!ready && !unreadable)) CircularProgressIndicator(color = colors.lime)
                }
                val uncertain = activity is AvatarActivity.Uncertain
                Text(
                    when {
                        unreadable -> strings.profilePhotoErrorUnreadable
                        uncertain -> strings.profilePhotoUncertain
                        activity is AvatarActivity.Failed -> strings.avatarFailureMessage(activity.failure)
                        busy -> strings.profilePhotoProcessing
                        else -> strings.profileCropHint
                    },
                    modifier = Modifier.heightIn(max = AppSpacing.lg * 3).verticalScroll(rememberScrollState()),
                    style = DnTheme.typography.body,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                    DnTintedButton(strings.cancel, viewModel::discardCrop, Modifier.weight(1f))
                    DnPrimaryButton(
                        when {
                            uncertain -> strings.profilePhotoRecheck
                            activity is AvatarActivity.Failed -> strings.retry
                            else -> strings.profileCropDone
                        },
                        if (uncertain) viewModel::recheckAvatar else viewModel::confirmCrop,
                        Modifier.weight(1f),
                        enabled = ready && !busy,
                    )
                }
            }
        }
    }
}
