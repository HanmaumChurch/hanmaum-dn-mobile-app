package com.hanmaum.dn.mobile.features.notification.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.hanmaum.dn.mobile.core.i18n.AppStrings
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.presentation.components.DnErrorState
import hanmaumdnapp.composeapp.generated.resources.Res
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay

internal enum class NotificationError(val asset: String) {
    Inbox("inbox"), Load("load"), Unavailable("unavailable");

    fun title(strings: AppStrings) = when (this) {
        Inbox -> strings.notificationsError
        Load -> strings.errorTitle
        Unavailable -> strings.announcementUnavailableTitle
    }

    fun actionLabel(strings: AppStrings) =
        if (this == Unavailable) strings.backToNotifications else strings.errorRetry
}

@Composable
internal fun NotificationErrorState(error: NotificationError, onAction: () -> Unit) {
    val strings = LocalStrings.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        DnErrorState(
            modifier = Modifier.verticalScroll(rememberScrollState()).heightIn(min = maxHeight),
            title = error.title(strings),
            body = if (error == NotificationError.Unavailable) strings.announcementUnavailableBody else strings.errorBody,
            actionLabel = error.actionLabel(strings),
            onRetry = onAction,
            illustration = { NotificationLion(error.asset) },
        )
    }
}

// The bundled GIFs are 25 fps. Reuse one bitmap instead of holding a full loop in memory.
internal const val FRAME_MILLIS = 40

internal interface LionGif {
    val durationMillis: Int
    fun frameAt(millis: Int): ImageBitmap
    fun close()
}

internal expect fun decodeLionGif(bytes: ByteArray): LionGif

@Composable
private fun NotificationLion(asset: String) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var animation by remember(asset) { mutableStateOf<LionGif?>(null) }
    var time by remember(asset) { mutableIntStateOf(0) }
    LaunchedEffect(asset, lifecycle) {
        val gif = try {
            decodeLionGif(Res.readBytes("files/notification/$asset.gif"))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Decorative artwork must never block recovery from the original error.
            return@LaunchedEffect
        }
        try {
            animation = gif
            if (gif.durationMillis <= 0 || coroutineContext[MotionDurationScale]?.scaleFactor == 0f) {
                awaitCancellation() // Keep the first frame visible without running a timer.
            }
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    delay(FRAME_MILLIS.toLong())
                    time = (time + FRAME_MILLIS) % gif.durationMillis
                }
            }
        } finally {
            animation = null
            gif.close()
        }
    }
    Canvas(Modifier.size(144.dp)) {
        val gif = animation ?: return@Canvas
        drawImage(gif.frameAt(time), dstSize = IntSize(size.width.toInt(), size.height.toInt()))
    }
}
