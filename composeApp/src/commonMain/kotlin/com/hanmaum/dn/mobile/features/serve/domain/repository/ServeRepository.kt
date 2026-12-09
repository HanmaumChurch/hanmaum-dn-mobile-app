package com.hanmaum.dn.mobile.features.serve.domain.repository

import com.hanmaum.dn.mobile.features.serve.domain.model.RegisterResult
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeOpportunity
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeOpportunityDetail
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeResult

interface ServeRepository {
    /** Upcoming 단기 사역 in the server's order, next start first. Empty is a result, not an error. */
    suspend fun getOpportunities(): ServeResult<List<ServeOpportunity>>

    /** One 단기 사역, readable also after its start. */
    suspend fun getOpportunity(publicId: String): ServeResult<ServeOpportunityDetail>

    /**
     * Signs the member up. No member id is sent; the server takes it from the token.
     * Idempotent: repeating it after an unclear outcome answers with the existing sign-up.
     */
    suspend fun register(publicId: String): RegisterResult
}
