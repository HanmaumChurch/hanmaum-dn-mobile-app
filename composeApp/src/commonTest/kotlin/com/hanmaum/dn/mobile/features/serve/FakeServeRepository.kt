package com.hanmaum.dn.mobile.features.serve

import com.hanmaum.dn.mobile.core.domain.model.MemberStatus
import com.hanmaum.dn.mobile.features.member.data.model.MemberResponse
import com.hanmaum.dn.mobile.features.member.domain.model.PreparedProfileImage
import com.hanmaum.dn.mobile.features.member.domain.repository.MemberRepository
import com.hanmaum.dn.mobile.features.serve.domain.model.RegisterResult
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeCategory
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeEligibility
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeOpportunity
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeOpportunityDetail
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeResult
import com.hanmaum.dn.mobile.features.serve.domain.repository.ServeRepository
import kotlinx.coroutines.CompletableDeferred
import kotlin.time.Instant

/**
 * Answers from queues, so a test can line up "first this, then that". A [CompletableDeferred]
 * in a queue holds the answer back until the test completes it.
 */
class FakeServeRepository : ServeRepository {
    val listAnswers = ArrayDeque<CompletableDeferred<ServeResult<List<ServeOpportunity>>>>()
    val detailAnswers = ArrayDeque<CompletableDeferred<ServeResult<ServeOpportunityDetail>>>()
    val registerAnswers = ArrayDeque<CompletableDeferred<RegisterResult>>()
    var listCalls = 0
    var detailCalls = 0
    var registerCalls = 0

    fun answerList(result: ServeResult<List<ServeOpportunity>>) = CompletableDeferred(result).also { listAnswers.addLast(it) }
    fun answerDetail(result: ServeResult<ServeOpportunityDetail>) = CompletableDeferred(result).also { detailAnswers.addLast(it) }
    fun answerRegister(result: RegisterResult) = CompletableDeferred(result).also { registerAnswers.addLast(it) }
    fun holdList() = CompletableDeferred<ServeResult<List<ServeOpportunity>>>().also { listAnswers.addLast(it) }
    fun holdRegister() = CompletableDeferred<RegisterResult>().also { registerAnswers.addLast(it) }

    override suspend fun getOpportunities(): ServeResult<List<ServeOpportunity>> {
        listCalls++
        return listAnswers.removeFirstOrNull()?.await() ?: ServeResult.Failed
    }

    override suspend fun getOpportunity(publicId: String): ServeResult<ServeOpportunityDetail> {
        detailCalls++
        return detailAnswers.removeFirstOrNull()?.await() ?: ServeResult.Failed
    }

    override suspend fun register(publicId: String): RegisterResult {
        registerCalls++
        return registerAnswers.removeFirstOrNull()?.await() ?: RegisterResult.Failed
    }

    companion object {
        fun opportunity(id: String = "o1", count: Long = 8, capacity: Int = 12) = ServeOpportunity(
            publicId = id,
            title = "주차 안내",
            category = ServeCategory.SERVICE,
            startsAt = Instant.parse("2026-12-13T09:00:00Z"),
            location = "교회 주차장",
            capacity = capacity,
            eligibility = ServeEligibility.OPEN_TO_ALL,
            registrationCount = count,
            registered = false,
        )

        fun detail(
            count: Long = 8,
            capacity: Int = 12,
            registered: Boolean = false,
            hasStarted: Boolean = false,
            cancelled: Boolean = false,
        ) = ServeOpportunityDetail(
            publicId = "o1",
            title = "주차 안내",
            category = ServeCategory.SERVICE,
            startsAt = Instant.parse("2026-12-13T09:00:00Z"),
            location = "교회 주차장",
            capacity = capacity,
            eligibility = ServeEligibility.OPEN_TO_ALL,
            registrationCount = count,
            registered = registered,
            contactPerson = "김집사",
            qualificationText = null,
            description = null,
            hasStarted = hasStarted,
            cancelled = cancelled,
        )
    }
}

class FakeMembers : MemberRepository {
    var status: MemberStatus? = MemberStatus.ACTIVE
    var profileCalls = 0

    override suspend fun getMyProfile(): Result<MemberResponse> {
        profileCalls++
        val current = status ?: return Result.failure(IllegalStateException("offline"))
        return Result.success(MemberResponse(publicId = "p1", firstName = "길동", lastName = "홍", status = current))
    }

    override suspend fun updateMyProfile(
        phoneNumber: String?, birthDate: String?,
        street: String?, houseNumber: String?, zipCode: String?, city: String?,
        identityStatus: String?, workOrSchool: String?,
    ): Result<MemberResponse> = getMyProfile()

    override suspend fun uploadProfileImage(
        image: PreparedProfileImage,
        onProgress: (sent: Long, total: Long?) -> Unit,
    ): Result<MemberResponse> = getMyProfile()

    override suspend fun deleteProfileImage(): Result<MemberResponse> = getMyProfile()
}
