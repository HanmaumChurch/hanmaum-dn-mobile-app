package com.hanmaum.dn.mobile.features.member.domain.repository

/** The member's own account as a whole, as opposed to the profile inside it. */
interface AccountRepository {
    /**
     * Deletes the signed-in member's account (HDT-277). Success also covers an account that is
     * already gone, so a repeat after a lost answer ends the same way.
     *
     * A failure means the deletion is not confirmed; it carries an [AccountDeletionException].
     */
    suspend fun deleteMyAccount(): Result<Unit>
}

enum class AccountDeletionFailure {
    /** No usable answer: the account may or may not be deleted. */
    UNCONFIRMED,

    /** The server refused or could not do it; the account is unchanged. */
    REFUSED,
}

class AccountDeletionException(val failure: AccountDeletionFailure) : Exception("Account deletion failed: $failure")
