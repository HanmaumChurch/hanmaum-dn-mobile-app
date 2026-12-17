package com.hanmaum.dn.mobile.features.announcement.domain.model

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class AnnouncementCoverTest {
    @Test
    fun signedUrlsRefreshWithoutReusingReplacedImages() {
        val item = Json.decodeFromString<Announcement>(
            """{"id":"1","title":"A","body":"B","startAt":"today","endAt":null,"category":"NOTICE","isPinned":false,"imageUrl":"full","thumbnailUrl":"small","imageVersion":"v1"}"""
        )
        assertEquals("small", item.coverUrl(false))
        assertEquals("full", item.coverUrl(true))
        assertNotEquals(item.coverCacheKey(false), item.coverCacheKey(true))
        assertEquals(item.coverCacheKey(true), item.copy(imageUrl = "fresh").coverCacheKey(true))
        assertNotEquals(item.coverCacheKey(true), item.copy(imageVersion = "v2").coverCacheKey(true))
        val onlyPreview = item.copy(imageUrl = null)
        assertEquals("small", onlyPreview.coverUrl(false))
        assertNull(onlyPreview.coverUrl(true))
        val fullOnly = item.copy(thumbnailUrl = null)
        assertEquals(fullOnly.coverCacheKey(false), fullOnly.coverCacheKey(true))
        assertNotEquals(fullOnly.coverMemoryKey(false), fullOnly.coverMemoryKey(true))
        val legacy = item.copy(imageVersion = null, thumbnailUrl = null)
        assertEquals("full", legacy.coverUrl(false))
        assertNull(legacy.coverCacheKey(false))
        assertNull(legacy.copy(imageUrl = null).coverUrl(false))
    }
}
