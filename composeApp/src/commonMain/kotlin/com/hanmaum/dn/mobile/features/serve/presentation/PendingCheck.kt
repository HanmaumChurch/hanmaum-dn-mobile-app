package com.hanmaum.dn.mobile.features.serve.presentation

import com.hanmaum.dn.mobile.core.domain.model.MemberStatus
import com.hanmaum.dn.mobile.features.member.domain.repository.MemberRepository

/**
 * After a 403, the same check the check-in does (#278): a PENDING member belongs on the waiting
 * screen. Any other status, or a failed lookup, leaves the access hint on screen.
 */
internal suspend fun MemberRepository.isPending(): Boolean =
    getMyProfile().getOrNull()?.status == MemberStatus.PENDING
