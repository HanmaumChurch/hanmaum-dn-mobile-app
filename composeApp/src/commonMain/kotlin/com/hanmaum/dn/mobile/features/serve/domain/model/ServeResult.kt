package com.hanmaum.dn.mobile.features.serve.domain.model

/** Typed outcome of reading 단기 사역, keeping Ktor and HTTP status codes out of the ViewModels. */
sealed interface ServeResult<out T> {
    data class Success<T>(val data: T) : ServeResult<T>

    /** 404 SERVE_OPPORTUNITY_NOT_FOUND. */
    data object NotFound : ServeResult<Nothing>

    /** 403: the account is not (or no longer) an approved member. */
    data object Forbidden : ServeResult<Nothing>

    /** Network failure, an unknown status or an unreadable body: worth a retry. */
    data object Failed : ServeResult<Nothing>
}

/**
 * Typed outcome of signing up (PUT …/registration). The code decides, never the bare 409:
 * it means full, already started or cancelled.
 */
sealed interface RegisterResult {
    /** Signed up, or already signed up on a retry or from another device. */
    data class Success(val detail: ServeOpportunityDetail) : RegisterResult

    /** 409 SERVE_OPPORTUNITY_FULL. */
    data object Full : RegisterResult

    /** 409 SERVE_OPPORTUNITY_STARTED: the start passed by the server's clock. */
    data object Started : RegisterResult

    /** 409 SERVE_OPPORTUNITY_CANCELLED: called off, possibly while the page was open. */
    data object Cancelled : RegisterResult

    /** 404 SERVE_OPPORTUNITY_NOT_FOUND. */
    data object NotFound : RegisterResult

    data object Forbidden : RegisterResult

    /** No answer or an unknown one. The sign-up may or may not have arrived; a retry settles it. */
    data object Failed : RegisterResult
}
