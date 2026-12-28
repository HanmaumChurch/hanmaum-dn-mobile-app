package com.hanmaum.dn.mobile.features.serve.data

import com.hanmaum.dn.mobile.features.serve.data.repository.ServeRepositoryImpl
import com.hanmaum.dn.mobile.features.serve.domain.model.RegisterResult
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeCategory
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeEligibility
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeOpportunity
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeOpportunityDetail
import com.hanmaum.dn.mobile.features.serve.domain.model.ServeResult
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.encodedPath
import io.ktor.http.headersOf
import io.ktor.http.takeFrom
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

private const val PROBLEM_JSON = "application/problem+json"

private fun mockClient(
    body: String,
    status: HttpStatusCode = HttpStatusCode.OK,
    contentType: String = ContentType.Application.Json.toString(),
    onRequest: (HttpRequestData) -> Unit = {},
): HttpClient = HttpClient(MockEngine { request ->
    onRequest(request)
    respond(content = body, status = status, headers = headersOf(HttpHeaders.ContentType, contentType))
}) {
    // Same settings as the app's client in NetworkClient.kt.
    install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true; isLenient = true }) }
    defaultRequest {
        if (url.host.isBlank()) {
            val path = url.encodedPath.removePrefix("/")
            url.takeFrom("http://localhost")
            url.encodedPath = "/$path"
        }
    }
}

private fun problem(status: Int, code: String) =
    """{"type":"about:blank","title":"Conflict","status":$status,"detail":"Refused.","instance":"/x","code":"$code"}"""

/** Shapes follow hanmaum-dn-server's ServeDtos.kt and docs/design/HDN-444.md. */
class ServeRepositoryImplTest {

    private val listJson = """
        {"success":true,"message":null,"data":[
          {"publicId":"o1","title":"주차 안내","category":"SERVICE","startsAt":"2026-12-13T09:00:00Z",
           "location":"교회 주차장","capacity":12,"eligibility":"OPEN_TO_ALL","registrationCount":8,"registered":false},
          {"publicId":"o2","title":"새 순서","category":"SOMETHING_NEW","startsAt":"2026-12-20T09:00:00Z",
           "location":"본당","capacity":3,"eligibility":"QUALIFICATION_REQUIRED","registrationCount":3,"registered":true}
        ]}
    """.trimIndent()

    private val detailJson = """
        {"success":true,"message":null,"data":
          {"publicId":"o1","title":"주차 안내","category":"CLEANING","startsAt":"2026-12-13T09:00:00Z",
           "location":"교회 주차장","capacity":12,"eligibility":"QUALIFICATION_REQUIRED","registrationCount":9,
           "registered":true,"contactPerson":"김집사","qualificationText":"운전면허","description":null,"hasStarted":false}}
    """.trimIndent()

    @Test
    fun theListIsReadFromTheServeOpportunitiesPath() = runTest {
        var seen: HttpRequestData? = null
        ServeRepositoryImpl(mockClient(listJson) { seen = it }).getOpportunities()

        val request = assertNotNull(seen)
        assertEquals(HttpMethod.Get, request.method)
        assertEquals("/serve/opportunities", request.url.encodedPath)
    }

    @Test
    fun theListKeepsTheServerOrderAndMapsEveryField() = runTest {
        val result = ServeRepositoryImpl(mockClient(listJson)).getOpportunities()

        val rows = assertIs<ServeResult.Success<*>>(result).data as List<*>
        assertEquals(2, rows.size)
        val first = assertIs<ServeOpportunity>(rows[0])
        assertEquals("o1", first.publicId)
        assertEquals(ServeCategory.SERVICE, first.category)
        assertEquals(Instant.parse("2026-12-13T09:00:00Z"), first.startsAt)
        assertEquals(8L, first.registrationCount)
        assertEquals(12, first.capacity)
        assertEquals(ServeEligibility.OPEN_TO_ALL, first.eligibility)
        assertFalse(first.registered)
    }

    @Test
    fun anUnknownCategoryKeepsTheRow() = runTest {
        val result = ServeRepositoryImpl(mockClient(listJson)).getOpportunities()

        val second = (assertIs<ServeResult.Success<*>>(result).data as List<*>)[1]
            as ServeOpportunity
        assertEquals(ServeCategory.UNKNOWN, second.category)
        assertTrue(second.registered)
    }

    @Test
    fun anEmptyListIsASuccess() = runTest {
        val result = ServeRepositoryImpl(mockClient("""{"success":true,"data":[]}""")).getOpportunities()

        assertEquals(ServeResult.Success(emptyList()), result)
    }

    @Test
    fun anEnvelopeWithoutSuccessIsAFailure() = runTest {
        val result = ServeRepositoryImpl(mockClient("""{"success":false,"data":[]}""")).getOpportunities()

        assertEquals(ServeResult.Failed, result)
    }

    @Test
    fun aSuccessWithoutDataIsAFailure() = runTest {
        val repository = ServeRepositoryImpl(mockClient("""{"success":true}"""))

        assertEquals(ServeResult.Failed, repository.getOpportunities())
        assertEquals(ServeResult.Failed, repository.getOpportunity("o1"))
        assertEquals(RegisterResult.Failed, repository.register("o1"))
    }

    @Test
    fun theDetailMapsNullableFieldsAndTheOwnSignUp() = runTest {
        var seen: HttpRequestData? = null
        val result = ServeRepositoryImpl(mockClient(detailJson) { seen = it }).getOpportunity("o1")

        assertEquals("/serve/opportunities/o1", assertNotNull(seen).url.encodedPath)
        val detail = assertIs<ServeResult.Success<ServeOpportunityDetail>>(result).data
        assertEquals("김집사", detail.contactPerson)
        assertEquals("운전면허", detail.qualificationText)
        assertNull(detail.description)
        assertTrue(detail.registered)
        assertFalse(detail.hasStarted)
        assertEquals(9L, detail.registrationCount)
    }

    @Test
    fun aMissingOpportunityIsNotFound() = runTest {
        val client = mockClient(problem(404, "SERVE_OPPORTUNITY_NOT_FOUND"), HttpStatusCode.NotFound, PROBLEM_JSON)

        assertEquals(ServeResult.NotFound, ServeRepositoryImpl(client).getOpportunity("o1"))
    }

    @Test
    fun aForbiddenReadIsForbidden() = runTest {
        val client = mockClient("""{"status":403}""", HttpStatusCode.Forbidden)

        assertEquals(ServeResult.Forbidden, ServeRepositoryImpl(client).getOpportunities())
        assertEquals(ServeResult.Forbidden, ServeRepositoryImpl(client).getOpportunity("o1"))
    }

    @Test
    fun aServerErrorIsAFailure() = runTest {
        val client = mockClient("oops", HttpStatusCode.InternalServerError, ContentType.Text.Plain.toString())

        assertEquals(ServeResult.Failed, ServeRepositoryImpl(client).getOpportunities())
    }

    @Test
    fun aBrokenConnectionIsAFailure() = runTest {
        val client = HttpClient(MockEngine { throw IllegalStateException("offline") })

        assertEquals(ServeResult.Failed, ServeRepositoryImpl(client).getOpportunities())
        assertEquals(RegisterResult.Failed, ServeRepositoryImpl(client).register("o1"))
    }

    @Test
    fun signingUpIsAPutWithoutBody() = runTest {
        var seen: HttpRequestData? = null
        val result = ServeRepositoryImpl(mockClient(detailJson) { seen = it }).register("o1")

        val request = assertNotNull(seen)
        assertEquals(HttpMethod.Put, request.method)
        assertEquals("/serve/opportunities/o1/registration", request.url.encodedPath)
        assertIs<OutgoingContent.NoContent>(request.body)
        assertTrue(assertIs<RegisterResult.Success>(result).detail.registered)
    }

    @Test
    fun aFullOpportunityRefusesBySignUpCode() = runTest {
        val client = mockClient(problem(409, "SERVE_OPPORTUNITY_FULL"), HttpStatusCode.Conflict, PROBLEM_JSON)

        assertEquals(RegisterResult.Full, ServeRepositoryImpl(client).register("o1"))
    }

    @Test
    fun aStartedOpportunityRefusesBySignUpCode() = runTest {
        val client = mockClient(problem(409, "SERVE_OPPORTUNITY_STARTED"), HttpStatusCode.Conflict, PROBLEM_JSON)

        assertEquals(RegisterResult.Started, ServeRepositoryImpl(client).register("o1"))
    }

    @Test
    fun aCancelledOpportunityRefusesBySignUpCode() = runTest {
        val client = mockClient(problem(409, "SERVE_OPPORTUNITY_CANCELLED"), HttpStatusCode.Conflict, PROBLEM_JSON)

        assertEquals(RegisterResult.Cancelled, ServeRepositoryImpl(client).register("o1"))
    }

    @Test
    fun theDetailReadsTheCancellationAndTreatsAMissingFieldAsNotCancelled() = runTest {
        val cancelledJson = detailJson.replace("\"hasStarted\":false", "\"hasStarted\":false,\"cancelled\":true")
        val cancelled = ServeRepositoryImpl(mockClient(cancelledJson)).getOpportunity("o1")
        val older = ServeRepositoryImpl(mockClient(detailJson)).getOpportunity("o1")

        assertTrue(assertIs<ServeResult.Success<ServeOpportunityDetail>>(cancelled).data.cancelled)
        assertFalse(assertIs<ServeResult.Success<ServeOpportunityDetail>>(older).data.cancelled)
    }

    @Test
    fun signingUpForAMissingOpportunityIsNotFound() = runTest {
        val client = mockClient(problem(404, "SERVE_OPPORTUNITY_NOT_FOUND"), HttpStatusCode.NotFound, PROBLEM_JSON)

        assertEquals(RegisterResult.NotFound, ServeRepositoryImpl(client).register("o1"))
    }

    @Test
    fun aForbiddenSignUpIsForbidden() = runTest {
        val client = mockClient("{}", HttpStatusCode.Forbidden)

        assertEquals(RegisterResult.Forbidden, ServeRepositoryImpl(client).register("o1"))
    }

    @Test
    fun anUnknownConflictCodeIsAFailure() = runTest {
        // Only the documented codes are states of their own; a bare 409 decides nothing.
        val client = mockClient(problem(409, "SOMETHING_ELSE"), HttpStatusCode.Conflict, PROBLEM_JSON)

        assertEquals(RegisterResult.Failed, ServeRepositoryImpl(client).register("o1"))
    }
}
