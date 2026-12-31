package com.hanmaum.dn.mobile.features.announcement.presentation

import com.hanmaum.dn.mobile.core.i18n.AppStrings
import com.hanmaum.dn.mobile.features.announcement.domain.model.Announcement

internal fun Announcement.categoryLabel(strings: AppStrings): String = when (category) {
    "MINISTRY" -> strings.ministryDetailTitle
    "NOTICE" -> strings.categoryNotice
    "RELEASE_NOTE" -> strings.categoryReleaseNote
    "EVENT" -> strings.categoryEvent
    else -> strings.notifications
}

internal fun Announcement.homeContact(strings: AppStrings): String? =
    contact?.trim()?.takeIf { it.isNotEmpty() }?.let { "${strings.ministryContact} $it" }
