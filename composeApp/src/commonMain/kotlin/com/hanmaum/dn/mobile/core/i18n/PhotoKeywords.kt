package com.hanmaum.dn.mobile.core.i18n

/**
 * Parts of the Korean names the server sends, used to pick a bundled photo.
 * Data to match against, never shown: these stay Korean in every app language.
 */
internal object PhotoKeywords {
    const val WORSHIP = "찬양"
    const val MEDIA = "미디어"
    const val KITCHEN = "주방"
    const val NEWCOMERS = "새가족"

    val baptism = listOf("세례", "입교")
    val mentoring = listOf("일대일", "1:1")
    val quietTime = listOf("큐베세", "큐티베이직", "QBS")
    const val DISCIPLESHIP = "제자"
    const val BIBLE_PANORAMA = "성경파노라마"
    const val OLD_TESTAMENT = "성경개관구약"
    const val NEW_TESTAMENT = "성경개관신약"
}
