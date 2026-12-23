package com.hanmaum.dn.mobile.core.i18n

import kotlinx.datetime.DatePeriod

data class FaithLifeStrings(
    val seed: String,
    val sprout: String,
    val young: String,
    val mature: String,
    val blooming: String,
    val unavailable: String,
    val incomplete: String,
    val streaks: String,
    val sunday: String,
    val quietTime: String,
    val recitation: String,
    val current: String,
    val longest: String,
    val lifetime: String,
    val sundays: (Long) -> String,
    val weeks: (Long) -> String,
    val days: (Long) -> String,
    val age: (DatePeriod) -> String,
)

internal val faithKo = FaithLifeStrings(
    seed = "믿음의 씨앗을 심었어요",
    sprout = "작은 새싹이 돋았어요",
    young = "새싹이 나무로 자랐어요",
    mature = "믿음의 나무가 크게 자랐어요",
    blooming = "믿음의 나무에 꽃이 피었어요",
    unavailable = "아직 나무의 성장 기록을 불러올 수 없어요",
    incomplete = "확인할 수 없는 기록은 –로 표시해요.",
    streaks = "나의 연속 기록",
    sunday = "주일 예배 출석",
    quietTime = "묵상 (QT)",
    recitation = "말씀 암송",
    current = "현재",
    longest = "최장",
    lifetime = "누적",
    sundays = { "${it}회" },
    weeks = { "${it}주" },
    days = { "${it}일" },
    age = {
        when {
            it.years > 0 -> "앱에 가입한 지 ${it.years}년"
            it.months > 0 -> "앱에 가입한 지 ${it.months}개월"
            it.days > 0 -> "앱에 가입한 지 ${it.days}일"
            else -> "오늘 앱에 가입했어요"
        }
    },
)

internal val faithEn = FaithLifeStrings(
    seed = "Your seed of faith is planted",
    sprout = "Your seed has sprouted",
    young = "Your sprout is now a young tree",
    mature = "Your tree of faith has grown tall",
    blooming = "Your tree of faith is in bloom",
    unavailable = "Tree growth is unavailable right now",
    incomplete = "A dash means the record is unavailable.",
    streaks = "My streaks",
    sunday = "Sunday worship",
    quietTime = "Quiet time (QT)",
    recitation = "Memorization",
    current = "Current",
    longest = "Best",
    lifetime = "Lifetime",
    sundays = { if (it == 1L) "1 Sunday" else "$it Sundays" },
    weeks = { if (it == 1L) "1 week" else "$it weeks" },
    days = { if (it == 1L) "1 day" else "$it days" },
    age = {
        when {
            it.years > 0 -> "Joined the app ${it.years} year${if (it.years == 1) "" else "s"} ago"
            it.months > 0 -> "Joined the app ${it.months} month${if (it.months == 1) "" else "s"} ago"
            it.days > 0 -> "Joined the app ${it.days} day${if (it.days == 1) "" else "s"} ago"
            else -> "Joined the app today"
        }
    },
)
