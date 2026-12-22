package com.hanmaum.dn.mobile.features.training.presentation.list

import com.hanmaum.dn.mobile.features.training.domain.model.Training

/** The 양육 list's filter. Follows the server's flag and keeps the server's order. */
internal enum class TrainingFilter {
    ALL, OPEN, CLOSED;

    fun apply(trainings: List<Training>): List<Training> = when (this) {
        ALL -> trainings
        OPEN -> trainings.filter { it.openForRegistration }
        CLOSED -> trainings.filterNot { it.openForRegistration }
    }
}
