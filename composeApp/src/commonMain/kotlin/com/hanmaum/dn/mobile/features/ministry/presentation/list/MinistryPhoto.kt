package com.hanmaum.dn.mobile.features.ministry.presentation.list

import com.hanmaum.dn.mobile.core.i18n.PhotoKeywords
import hanmaumdnapp.composeapp.generated.resources.Res
import hanmaumdnapp.composeapp.generated.resources.ministry_kitchen
import hanmaumdnapp.composeapp.generated.resources.ministry_media
import hanmaumdnapp.composeapp.generated.resources.ministry_welcome
import hanmaumdnapp.composeapp.generated.resources.ministry_worship
import org.jetbrains.compose.resources.DrawableResource

/**
 * The bundled photo for a team without its own image. The server sends no team type, so the
 * name decides; a team nobody foresaw gets no photo rather than a wrong one.
 */
internal fun ministryPhoto(name: String): DrawableResource? = when {
    PhotoKeywords.WORSHIP in name -> Res.drawable.ministry_worship
    PhotoKeywords.MEDIA in name -> Res.drawable.ministry_media
    PhotoKeywords.KITCHEN in name -> Res.drawable.ministry_kitchen
    PhotoKeywords.NEWCOMERS in name -> Res.drawable.ministry_welcome
    else -> null
}
