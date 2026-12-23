package com.hanmaum.dn.mobile.core.i18n

/** Canonical assignment names and legacy aliases returned by the ministry catalog. */
internal enum class FaithMinistry(val korean: String, val english: String, vararg val aliases: String) {
    MEDIA("DMU", "DMU", "미디어팀"),
    PLANNING("PO팀", "Planning"),
    DEVELOPMENT("개발팀", "Programming"),
    CARPOOL("카풀팀", "Carpool"),
    OUTREACH("노방전도", "Street outreach", "노방전도팀"),
    REFUGE("난민선교", "Refugee missions", "난민선교팀"),
    CHOIR("찬양대", "Choir"),
    WORSHIP("찬양팀", "Worship team"),
    USHERS("안내", "Ushers", "안내팀"),
    NEWCOMERS("새가족", "Newcomers", "새가족팀"),
    TRAINING("양육팀", "Training coordination");

    fun label(strings: AppStrings) = if (strings === KoStrings) korean else english

    companion object {
        fun from(name: String): FaithMinistry? {
            val key = name.trim()
            return entries.firstOrNull { key == it.korean || key == it.english || key in it.aliases }
        }
    }
}
