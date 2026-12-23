package com.hanmaum.dn.mobile.features.training.presentation.list

import com.hanmaum.dn.mobile.core.i18n.PhotoKeywords
import hanmaumdnapp.composeapp.generated.resources.Res
import hanmaumdnapp.composeapp.generated.resources.training_baptism_confirmation
import hanmaumdnapp.composeapp.generated.resources.training_bible_panorama
import hanmaumdnapp.composeapp.generated.resources.training_discipleship
import hanmaumdnapp.composeapp.generated.resources.training_mentoring
import hanmaumdnapp.composeapp.generated.resources.training_new_testament
import hanmaumdnapp.composeapp.generated.resources.training_newcomers
import hanmaumdnapp.composeapp.generated.resources.training_old_testament
import hanmaumdnapp.composeapp.generated.resources.training_qbs
import org.jetbrains.compose.resources.DrawableResource

/**
 * The bundled photo for a course. The API carries neither an image nor the training code, so the
 * name decides, spaces ignored: the catalog writes 일대일제자양육, the external form 일대일 제자양육.
 */
internal fun trainingPhoto(name: String): DrawableResource? {
    val key = name.filterNot { it.isWhitespace() }.uppercase()
    return when {
        PhotoKeywords.NEWCOMERS in key -> Res.drawable.training_newcomers
        PhotoKeywords.baptism.any { it in key } -> Res.drawable.training_baptism_confirmation
        // Before 제자: 일대일제자양육 is the mentoring course.
        PhotoKeywords.mentoring.any { it in key } -> Res.drawable.training_mentoring
        PhotoKeywords.quietTime.any { it in key } -> Res.drawable.training_qbs
        PhotoKeywords.DISCIPLESHIP in key -> Res.drawable.training_discipleship
        PhotoKeywords.BIBLE_PANORAMA in key -> Res.drawable.training_bible_panorama
        PhotoKeywords.OLD_TESTAMENT in key -> Res.drawable.training_old_testament
        PhotoKeywords.NEW_TESTAMENT in key -> Res.drawable.training_new_testament
        else -> null
    }
}
