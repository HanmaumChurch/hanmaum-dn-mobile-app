package com.hanmaum.dn.mobile.features.faithlife.domain.repository

import com.hanmaum.dn.mobile.features.faithlife.domain.model.FaithLife

fun interface FaithLifeRepository {
    suspend fun load(): Result<FaithLife>
}
