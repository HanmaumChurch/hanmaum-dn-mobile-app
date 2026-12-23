package com.hanmaum.dn.mobile.features.faithlife.data.model

import com.hanmaum.dn.mobile.features.faithlife.domain.model.FaithLife
import com.hanmaum.dn.mobile.features.faithlife.domain.model.MinistryTerm
import com.hanmaum.dn.mobile.features.faithlife.domain.model.Streak
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

@Serializable
internal data class FaithLifeDto(
    val asOf: LocalDate,
    val appRegisteredOn: LocalDate? = null,
    val attendance: StreakDto? = null,
    val quietTime: StreakDto? = null,
    val recitation: StreakDto? = null,
    val completedTrainings: Set<String>? = null,
    val ministries: List<TermDto>? = null,
) {
    fun toDomain() = FaithLife(
        asOf, appRegisteredOn, attendance?.toDomain(), quietTime?.toDomain(), recitation?.toDomain(),
        completedTrainings, ministries?.map { MinistryTerm(it.name, it.startDate, it.endDate) },
    )
}

@Serializable
internal data class TermDto(val name: String, val startDate: LocalDate, val endDate: LocalDate? = null)

@Serializable
internal data class StreakDto(
    val current: Long? = null,
    val longest: Long? = null,
    val total: Long? = null,
) {
    fun toDomain() = Streak(current?.takeIf { it >= 0 }, longest?.takeIf { it >= 0 }, total?.takeIf { it >= 0 })
}
