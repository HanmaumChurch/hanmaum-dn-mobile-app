@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.hanmaum.dn.mobile.features.profile.data.image

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.uikit.LocalUIViewController
import com.hanmaum.dn.mobile.features.profile.domain.PickedProfileImage
import com.hanmaum.dn.mobile.features.profile.domain.ProfileImagePick
import com.hanmaum.dn.mobile.features.profile.domain.ProfileImagePicker
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIAdaptivePresentationControllerDelegateProtocol
import platform.UIKit.UIPresentationController
import platform.UIKit.presentationController
import platform.UIKit.UIViewController
import platform.darwin.NSObject

private const val IMAGE_TYPE = "public.image"

/** Where picked originals are copied before preparation; purged with the prepared files. */
internal fun profileImageTempDirectory(): String = NSTemporaryDirectory().trimEnd('/') + "/profile-image"

/** A private copy of the provider file. The provider deletes its own file once the callback returns. */
internal class IosPickedProfileImage(val path: String) : PickedProfileImage {
    override fun release() {
        NSFileManager.defaultManager.removeItemAtPath(path, null)
    }
}

// UIKit may attach the picker on a later run-loop turn. Only bound presentation,
// never the time a member spends browsing. A fast selection also proves presentation.
internal suspend fun <T> awaitPhotoSelection(
    selection: CompletableDeferred<T>,
    attached: () -> Boolean,
): T? {
    val presented = withTimeoutOrNull(3_000) {
        while (!selection.isCompleted && !attached()) delay(16)
        true
    } ?: false
    return if (presented) selection.await() else null
}

private class PickerDelegate : NSObject(), PHPickerViewControllerDelegateProtocol,
    UIAdaptivePresentationControllerDelegateProtocol {
    val selection = CompletableDeferred<List<*>>()

    override fun presentationControllerDidDismiss(presentationController: UIPresentationController) {
        selection.complete(emptyList<Any>())
    }

    override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
        // Complete once, even if a swipe dismissal also delivers a callback.
        selection.complete(didFinishPicking)
    }
}

private class IosProfileImagePicker(private val host: UIViewController) : ProfileImagePicker {
    // Both UIKit delegates are weak. Retain the active one through dismissal.
    private var delegate: PickerDelegate? = null

    override suspend fun pick(): ProfileImagePick {
        if (delegate != null) return ProfileImagePick.Unreadable
        // Use the window that owns this screen and wait out the action sheet.
        val presenter = withTimeoutOrNull(2_000) {
            var root = host.view.window?.rootViewController
            while (root == null || root.presentedViewController != null || root.isBeingDismissed()) {
                delay(16)
                root = host.view.window?.rootViewController
            }
            root
        } ?: return ProfileImagePick.Unreadable
        if (delegate != null) return ProfileImagePick.Unreadable
        val controller = PHPickerViewController(PHPickerConfiguration().apply {
            filter = PHPickerFilter.imagesFilter
            selectionLimit = 1
        })
        val active = PickerDelegate()
        delegate = active
        controller.delegate = active
        val results = try {
            controller.presentationController?.delegate = active
            presenter.presentViewController(controller, animated = true) {
                // A cancelled or timed-out presentation must never leave an orphaned gallery.
                if (delegate !== active && controller.presentingViewController != null &&
                    !controller.isBeingDismissed()
                ) {
                    controller.dismissViewControllerAnimated(false, null)
                }
            }
            controller.presentationController?.delegate = active
            awaitPhotoSelection(active.selection) {
                controller.presentingViewController != null && controller.view.window != null
            }
        } finally {
            // Also dismiss on coroutine cancellation. No animation callback gates file loading.
            if (controller.presentingViewController != null && !controller.isBeingDismissed()) {
                controller.dismissViewControllerAnimated(false, null)
            }
            controller.delegate = null
            controller.presentationController?.delegate = null
            delegate = null
        } ?: return ProfileImagePick.Unreadable
        if (results.isEmpty()) return ProfileImagePick.Cancelled
        val result = results.first() as? PHPickerResult ?: return ProfileImagePick.Unreadable
        return loadPickedFile(result)
    }
}

private suspend fun loadPickedFile(result: PHPickerResult): ProfileImagePick {
    val path = withTimeoutOrNull(120_000) {
        suspendCancellableCoroutine<String?> { continuation ->
            val progress = result.itemProvider.loadFileRepresentationForTypeIdentifier(IMAGE_TYPE) { url, _ ->
                // The URL expires on callback return. Clean up even if cancellation races delivery.
                val copy = url?.let(::copyToPrivateTemp)
                continuation.resume(copy) { _, undelivered, _ ->
                    undelivered?.let { IosPickedProfileImage(it).release() }
                }
            }
            continuation.invokeOnCancellation { progress.cancel() }
        }
    } ?: return ProfileImagePick.Unreadable
    return ProfileImagePick.Selected(IosPickedProfileImage(path))
}

private fun copyToPrivateTemp(source: NSURL): String? {
    val manager = NSFileManager.defaultManager
    val dir = profileImageTempDirectory()
    manager.createDirectoryAtPath(dir, withIntermediateDirectories = true, attributes = null, error = null)
    val target = "$dir/picked-${NSUUID().UUIDString}"
    val ok = manager.copyItemAtURL(source, toURL = NSURL.fileURLWithPath(target), error = null)
    return target.takeIf { ok }
}

@Composable
actual fun rememberProfileImagePicker(): ProfileImagePicker {
    val host = LocalUIViewController.current
    return remember(host) { IosProfileImagePicker(host) }
}
