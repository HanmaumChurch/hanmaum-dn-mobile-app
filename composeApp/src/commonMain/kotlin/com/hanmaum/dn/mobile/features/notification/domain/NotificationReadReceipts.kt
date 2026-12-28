package com.hanmaum.dn.mobile.features.notification.domain

import com.hanmaum.dn.mobile.core.domain.repository.TokenStorage
import com.hanmaum.dn.mobile.core.security.currentSessionScope
import com.hanmaum.dn.mobile.features.notification.domain.repository.NotificationRepository

/**
 * Tells the server which notifications were opened, and keeps what it could not deliver.
 *
 * A notification opened offline would otherwise stay unread for good: the tap is consumed by
 * then, and retrying the page only loads its content. Whoever gets an answer from the server
 * calls [retryOpen]. A receipt belongs to the member who opened the notification and is never
 * sent for anyone else. Called from the main thread only.
 */
class NotificationReadReceipts(
    private val repository: NotificationRepository,
    private val tokens: TokenStorage,
) {
    private data class Receipt(val owner: String, val publicId: String)

    private val open = linkedSetOf<Receipt>()
    private val sending = mutableSetOf<Receipt>()

    /** Asked for again while still on its way, e.g. waiting for a timeout after a reconnect. */
    private val askedAgain = mutableSetOf<Receipt>()

    /** True while the server may still list an opened notification as unread. */
    fun isOpen(publicId: String): Boolean =
        tokens.currentSessionScope()?.let { Receipt(it, publicId) in open } == true

    suspend fun markRead(publicId: String) {
        val owner = tokens.currentSessionScope() ?: return
        val receipt = Receipt(owner, publicId)
        // Before sending, so a cancelled caller leaves it behind too.
        open += receipt
        send(receipt)
    }

    suspend fun retryOpen() {
        open.toList().forEach { send(it) }
    }

    /** On logout: what is left belongs to the session that just ended. */
    fun clear() {
        open.clear()
        askedAgain.clear()
    }

    private suspend fun send(receipt: Receipt) {
        if (!sending.add(receipt)) {
            askedAgain += receipt
            return
        }
        try {
            do {
                askedAgain -= receipt
                if (receipt.owner != tokens.currentSessionScope()) {
                    open -= receipt
                    return
                }
                if (repository.markRead(receipt.publicId).isSuccess) open -= receipt
            } while (receipt in open && receipt in askedAgain)
        } finally {
            sending -= receipt
            askedAgain -= receipt
        }
    }
}
