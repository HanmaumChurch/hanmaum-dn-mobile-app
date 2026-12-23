package com.hanmaum.dn.mobile.features.floorplan.data.repository

import com.hanmaum.dn.mobile.core.domain.model.ApiResponse
import com.hanmaum.dn.mobile.core.network.legacyOrWrappedBody
import com.hanmaum.dn.mobile.features.floorplan.data.model.CurrentGroupRoomsDto
import com.hanmaum.dn.mobile.features.floorplan.data.model.FloorDto
import com.hanmaum.dn.mobile.features.floorplan.data.model.RoomDto
import com.hanmaum.dn.mobile.features.floorplan.domain.model.Floor
import com.hanmaum.dn.mobile.features.floorplan.domain.model.GroupRooms
import com.hanmaum.dn.mobile.features.floorplan.domain.model.Room
import com.hanmaum.dn.mobile.features.floorplan.domain.repository.FloorPlanRepository
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException

class FloorPlanRepositoryImpl(
    private val client: HttpClient,
) : FloorPlanRepository {

    override suspend fun getFloors(): List<Floor> = try {
        val response = client.get("floorplan/floors")
        if (response.status != HttpStatusCode.OK) emptyList()
        else response.legacyOrWrappedBody<List<FloorDto>>().map { it.toDomain() }
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        emptyList()
    }

    override suspend fun getRooms(floorId: String): List<Room> = try {
        val response = client.get("floorplan/floors/$floorId/rooms")
        if (response.status != HttpStatusCode.OK) emptyList()
        else response.legacyOrWrappedBody<List<RoomDto>>().map { it.toDomain() }
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        emptyList()
    }

    override suspend fun getGroupRooms(): Result<GroupRooms> = try {
        val response = client.get("group-rooms/current")
        check(response.status == HttpStatusCode.OK) { "Unexpected status: ${response.status}" }
        val body = response.body<ApiResponse<CurrentGroupRoomsDto>>()
        check(body.success) { "Backend response was not successful" }
        Result.success(checkNotNull(body.data) { "Backend response contained no data" }.toDomain())
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }
}
