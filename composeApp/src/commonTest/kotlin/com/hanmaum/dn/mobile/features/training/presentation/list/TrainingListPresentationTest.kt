package com.hanmaum.dn.mobile.features.training.presentation.list

import com.hanmaum.dn.mobile.features.training.domain.model.RegistrationWindow
import com.hanmaum.dn.mobile.features.training.domain.model.Training
import hanmaumdnapp.composeapp.generated.resources.Res
import hanmaumdnapp.composeapp.generated.resources.training_baptism_confirmation
import hanmaumdnapp.composeapp.generated.resources.training_bible_panorama
import hanmaumdnapp.composeapp.generated.resources.training_discipleship
import hanmaumdnapp.composeapp.generated.resources.training_mentoring
import hanmaumdnapp.composeapp.generated.resources.training_new_testament
import hanmaumdnapp.composeapp.generated.resources.training_newcomers
import hanmaumdnapp.composeapp.generated.resources.training_old_testament
import hanmaumdnapp.composeapp.generated.resources.training_qbs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TrainingListPresentationTest {
    private fun training(id: String, open: Boolean) =
        Training(id, id, null, open, RegistrationWindow(null, null, false), null)

    @Test
    fun filtersKeepTheServerOrder() {
        val all = listOf(training("a", true), training("b", false), training("c", true))
        assertEquals(listOf("a", "b", "c"), TrainingFilter.ALL.apply(all).map { it.publicId })
        assertEquals(listOf("a", "c"), TrainingFilter.OPEN.apply(all).map { it.publicId })
        assertEquals(listOf("b"), TrainingFilter.CLOSED.apply(all).map { it.publicId })
    }

    @Test
    fun catalogAndDesignNamesFindTheirPhoto() {
        val photos = mapOf(
            "새가족반" to Res.drawable.training_newcomers,
            "세례입교" to Res.drawable.training_baptism_confirmation,
            "일대일제자양육" to Res.drawable.training_mentoring,
            "일대일 양육자 스쿨" to Res.drawable.training_mentoring,
            "큐티베이직세미나" to Res.drawable.training_qbs,
            "큐베세 (QBS)" to Res.drawable.training_qbs,
            "청년 파워 제자반" to Res.drawable.training_discipleship,
            "성경파노라마" to Res.drawable.training_bible_panorama,
            "성경 파노라마" to Res.drawable.training_bible_panorama,
            "성경개관 구약" to Res.drawable.training_old_testament,
            "성경개관구약" to Res.drawable.training_old_testament,
            "성경개관 신약" to Res.drawable.training_new_testament,
            "성경개관신약" to Res.drawable.training_new_testament,
        )
        photos.forEach { (name, photo) -> assertEquals(photo, trainingPhoto(name), name) }
        assertNull(trainingPhoto("새로운 과정"))
        assertNull(trainingPhoto("성경개관"))
    }
}
