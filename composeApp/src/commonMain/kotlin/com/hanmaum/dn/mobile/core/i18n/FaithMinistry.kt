package com.hanmaum.dn.mobile.core.i18n

/** Canonical assignment names and legacy aliases returned by the ministry catalog. */
internal enum class FaithMinistry(val korean: String, val english: String, vararg val aliases: String) {
    MEDIA("DMU", "DMU", "미디어"),
    PLANNING("PO", "Planning"),
    DEVELOPMENT("개발", "Programming"),
    CARPOOL("카풀", "Carpool"),
    OUTREACH("노방전도", "Street outreach"),
    REFUGE("난민", "Refugee missions", "난민선교"),
    CHOIR("찬양대", "Choir"),
    WORSHIP("찬양", "Worship team"),
    USHERS("안내", "Ushers"),
    NEWCOMERS("새가족", "Newcomers"),
    TRAINING("양육", "Training coordination");

    fun label(strings: AppStrings) = if (strings === KoStrings) korean else english

    companion object {
        private fun key(name: String) = name.filterNot { it.isWhitespace() }
            .removeSuffix("팀")
            .removeSuffix("사역")
            .removeSuffix("팀")
            .lowercase()

        private val byName = buildMap {
            for (team in FaithMinistry.entries) {
                put(key(team.korean), team)
                put(key(team.english), team)
                team.aliases.forEach { put(key(it), team) }
            }
        }

        fun from(name: String): FaithMinistry? = byName[key(name)]
    }
}
