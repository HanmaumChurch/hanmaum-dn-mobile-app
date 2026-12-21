package com.hanmaum.dn.mobile.features.profile.data.image

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hanmaum.dn.mobile.features.profile.domain.PickedProfileImage
import com.hanmaum.dn.mobile.features.profile.domain.ProfileImagePick
import com.hanmaum.dn.mobile.features.profile.domain.ProfileImagePicker
import kotlinx.coroutines.CompletableDeferred

/**
 * The URI the Photo Picker granted for this pick. It is read once by the
 * codec and never persisted, so no long-lived permission is taken.
 */
internal class AndroidPickedProfileImage(val uri: Uri) : PickedProfileImage {
    // Nothing is copied on Android: the codec streams straight from the URI.
    override fun release() = Unit
}

/**
 * Holds the one pick in flight. It lives in a [ViewModel], so it outlives the
 * Activity: when the system rotates or re-themes the app while the picker is
 * open, the recreated composition delivers the result to the same deferred the
 * suspended `pick()` is still waiting on. It is released with the ViewModel
 * store (the member left the screen for good), so no job hangs in `Picking`.
 */
internal class PendingPick : ViewModel() {
    private var deferred: CompletableDeferred<Uri?>? = null

    /** Starts a pick; null when one is already in flight. */
    fun begin(): CompletableDeferred<Uri?>? {
        if (deferred != null) return null
        return CompletableDeferred<Uri?>().also { deferred = it }
    }

    fun deliver(uri: Uri?) {
        deferred?.complete(uri)
    }

    fun finish(pick: CompletableDeferred<Uri?>) {
        if (deferred === pick) deferred = null
    }

    public override fun onCleared() {
        deferred?.complete(null)
        deferred = null
    }
}

@Composable
actual fun rememberProfileImagePicker(): ProfileImagePicker {
    val pending: PendingPick = viewModel { PendingPick() }
    // PickVisualMedia falls back to the document picker where the system Photo
    // Picker is missing — still without READ_MEDIA_IMAGES or storage access.
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        pending.deliver(uri)
    }
    return remember(launcher, pending) {
        object : ProfileImagePicker {
            override suspend fun pick(): ProfileImagePick {
                val deferred = pending.begin() ?: return ProfileImagePick.Unreadable
                return try {
                    launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    deferred.await()?.let { ProfileImagePick.Selected(AndroidPickedProfileImage(it)) }
                        ?: ProfileImagePick.Cancelled
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Exception) {
                    ProfileImagePick.Unreadable
                } finally {
                    pending.finish(deferred)
                }
            }
        }
    }
}
