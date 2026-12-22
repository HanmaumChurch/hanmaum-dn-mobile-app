package com.hanmaum.dn.mobile.features.ministry.presentation.list

import hanmaumdnapp.composeapp.generated.resources.Res
import hanmaumdnapp.composeapp.generated.resources.ministry_kitchen
import hanmaumdnapp.composeapp.generated.resources.ministry_media
import hanmaumdnapp.composeapp.generated.resources.ministry_welcome
import hanmaumdnapp.composeapp.generated.resources.ministry_worship
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MinistryPhotoTest {
    @Test
    fun knownTeamsHaveAPhotoAndOthersNone() {
        assertEquals(Res.drawable.ministry_worship, ministryPhoto("찬양팀"))
        assertEquals(Res.drawable.ministry_media, ministryPhoto("미디어팀"))
        assertEquals(Res.drawable.ministry_kitchen, ministryPhoto("주방 봉사팀"))
        assertEquals(Res.drawable.ministry_welcome, ministryPhoto("새가족팀"))
        assertNull(ministryPhoto("난민 사역"))
    }
}
