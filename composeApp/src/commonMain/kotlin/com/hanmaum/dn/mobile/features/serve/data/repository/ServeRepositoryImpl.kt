package com.hanmaum.dn.mobile.features.serve.data.repository

import com.hanmaum.dn.mobile.core.domain.model.ApiResponse
import com.hanmaum.dn.mobile.features.serve.data.model.ServeOpportunityDetailResponse
import com.hanmaum.dn.mobile.features.serve.data.model.ServeOpportunitySummaryResponse
import com.hanmaum.dn.mobile.features.serve.domain.model.RegisterResult
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeCategory
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeEligibility
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeOpportunity
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeOpportunityDetail
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeResult
import com.hanmaum.dn.mobile.features.serve.domain.repository.ServeRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.put
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Instant

/**
 * 단기 사역 over `/api/v1/serve/opportunities` (hanmaum-dn-server#444).
 *
 * Errors arrive as `application/problem+json`, which the client's content negotiation does not
 * read, so they are decoded here from the text. Only the documented codes become states of
 * their own; anything else is [ServeResult.Failed] / [RegisterResult.Failed] and offers a retry.
 */
class ServeRepositoryImpl(
    private val client: HttpClient,
) : ServeRepository {

    override suspend fun getOpportunities(): ServeResult<List<ServeOpportunity>> = read(
        request = { client.get(PATH) },
        decode = { response ->
            // A missing data field is a broken answer, not an empty list.
            response.body<ApiResponse<List<ServeOpportunitySummaryResponse>>>().successData()
                ?.map { it.toDomain() }
        },
    )

    override suspend fun getOpportunity(publicId: String): ServeResult<ServeOpportunityDetail> = read(
        request = { client.get("$PATH/$publicId") },
        decode = { response ->
            response.body<ApiResponse<ServeOpportunityDetailResponse>>().successData()?.toDomain()
        },
    )

    override suspend fun register(publicId: String): RegisterResult = try {
        // No body: the member comes from the token, the opportunity from the path.
        val response = client.put("$PATH/$publicId/registration")
        when {
            response.status.isSuccess() ->
                response.body<ApiResponse<ServeOpportunityDetailResponse>>().successData()
                    ?.let { RegisterResult.Success(it.toDomain()) }
                    ?: RegisterResult.Failed
            response.status == HttpStatusCode.Forbidden -> RegisterResult.Forbidden
            else -> when (response.problemCode()) {
                CODE_FULL -> RegisterResult.Full
                CODE_STARTED -> RegisterResult.Started
                CODE_CANCELLED -> RegisterResult.Cancelled
                CODE_NOT_FOUND -> RegisterResult.NotFound
                else -> RegisterResult.Failed
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        RegisterResult.Failed
    }

    /** The client has expectSuccess = false, so non-2xx comes back normally and is mapped here. */
    private suspend fun <T> read(
        request: suspend () -> HttpResponse,
        decode: suspend (HttpResponse) -> T?,
    ): ServeResult<T> = try {
        val response = request()
        when {
            response.status.isSuccess() -> decode(response)?.let { ServeResult.Success(it) } ?: ServeResult.Failed
            response.status == HttpStatusCode.Forbidden -> ServeResult.Forbidden
            response.problemCode() == CODE_NOT_FOUND -> ServeResult.NotFound
            else -> ServeResult.Failed
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        ServeResult.Failed
    }

    private fun <T> ApiResponse<T>.successData(): T? = data.takeIf { success }

    /** Null for a body that is no problem document. Cancellation is passed on. */
    private suspend fun HttpResponse.problemCode(): String? = try {
        problemJson.decodeFromString<ServeProblem>(bodyAsText()).code
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    /** The fields of hanmaum-dn-server's ServeProblem this app reads. */
    @Serializable
    private data class ServeProblem(val code: String? = null)

    // ─── Mappers ─────────────────────────────────────────────────────────────

    private fun ServeOpportunitySummaryResponse.toDomain() = ServeOpportunity(
        publicId = publicId,
        title = title,
        category = category(category),
        startsAt = Instant.parse(startsAt),
        location = location,
        capacity = capacity,
        eligibility = eligibility(eligibility),
        registrationCount = registrationCount,
        registered = registered,
    )

    private fun ServeOpportunityDetailResponse.toDomain() = ServeOpportunityDetail(
        publicId = publicId,
        title = title,
        category = category(category),
        startsAt = Instant.parse(startsAt),
        location = location,
        capacity = capacity,
        eligibility = eligibility(eligibility),
        registrationCount = registrationCount,
        registered = registered,
        contactPerson = contactPerson,
        qualificationText = qualificationText?.takeIf { it.isNotBlank() },
        description = description?.takeIf { it.isNotBlank() },
        hasStarted = hasStarted,
        cancelled = cancelled,
    )

    private fun category(wire: String): ServeCategory =
        ServeCategory.entries.firstOrNull { it.name == wire && it != ServeCategory.UNKNOWN } ?: ServeCategory.UNKNOWN

    /**
     * An unknown value reads as 자격 필요: claiming 누구나 for something that may need a
     * qualification is the worse mistake.
     */
    private fun eligibility(wire: String): ServeEligibility =
        if (wire == ServeEligibility.OPEN_TO_ALL.name) ServeEligibility.OPEN_TO_ALL else ServeEligibility.QUALIFICATION_REQUIRED

    private companion object {
        const val PATH = "serve/opportunities"
        const val CODE_NOT_FOUND = "SERVE_OPPORTUNITY_NOT_FOUND"
        const val CODE_FULL = "SERVE_OPPORTUNITY_FULL"
        const val CODE_STARTED = "SERVE_OPPORTUNITY_STARTED"
        const val CODE_CANCELLED = "SERVE_OPPORTUNITY_CANCELLED"

        val problemJson = Json { ignoreUnknownKeys = true }
    }
}
