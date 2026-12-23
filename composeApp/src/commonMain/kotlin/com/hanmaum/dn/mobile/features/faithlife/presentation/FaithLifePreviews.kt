package com.hanmaum.dn.mobile.features.faithlife.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.tooling.preview.Preview
import com.hanmaum.dn.mobile.core.i18n.FaithMinistry
import com.hanmaum.dn.mobile.core.i18n.KoStrings
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.presentation.theme.AppTheme
import com.hanmaum.dn.mobile.features.faithlife.domain.model.FaithLife
import com.hanmaum.dn.mobile.features.faithlife.domain.model.MinistryTerm
import com.hanmaum.dn.mobile.features.faithlife.domain.model.Streak
import kotlinx.datetime.LocalDate

@Preview(widthDp = 393, heightDp = 972)
@Composable
private fun LightSeedPreview() = StagePreview(0, dark = false)

@Preview(widthDp = 393, heightDp = 972)
@Composable
private fun LightSproutPreview() = StagePreview(12, dark = false)

@Preview(widthDp = 393, heightDp = 972)
@Composable
private fun LightYoungTreePreview() = StagePreview(36, dark = false)

@Preview(widthDp = 393, heightDp = 972)
@Composable
private fun LightMatureTreePreview() = StagePreview(118, dark = false)

@Preview(widthDp = 393, heightDp = 972)
@Composable
private fun SeedPreview() = StagePreview(0)

@Preview(widthDp = 393, heightDp = 972)
@Composable
private fun SproutPreview() = StagePreview(12)

@Preview(widthDp = 393, heightDp = 972)
@Composable
private fun YoungTreePreview() = StagePreview(36)

@Preview(widthDp = 393, heightDp = 972)
@Composable
private fun MatureTreePreview() = StagePreview(118)

@Preview(widthDp = 393, heightDp = 972)
@Composable
private fun MinistriesWithoutGrowthPreview() = StagePreview(null, dark = false)

@Composable
private fun StagePreview(sundays: Long?, dark: Boolean = true) {
    val past = listOf(
        FaithMinistry.CARPOOL, FaithMinistry.OUTREACH, FaithMinistry.DEVELOPMENT,
        FaithMinistry.REFUGE, FaithMinistry.PLANNING, FaithMinistry.CHOIR,
    )
    val life = FaithLife(
        asOf = LocalDate(2026, 12, 20),
        appRegisteredOn = LocalDate(2019, 12, 20),
        attendance = sundays?.let { Streak(minOf(it, 8), minOf(it, 24), it) },
        quietTime = Streak(0, 84, 465),
        recitation = Streak(6, 42, 327),
        completedTrainings = setOf("QT_BASIC_SEMINAR", "ONE_ON_ONE", "YOUTH_POWER_DISCIPLESHIP"),
        ministries = past.mapIndexed { index, name ->
            MinistryTerm(name.korean, LocalDate(2020 + index, 1, 1), LocalDate(2020 + index, 12, 1))
        } + listOf(
            MinistryTerm(FaithMinistry.WORSHIP.korean, LocalDate(2026, 5, 1), null),
            MinistryTerm(FaithMinistry.MEDIA.korean, LocalDate(2026, 2, 1), null),
        ),
    )
    AppTheme(darkTheme = dark) {
        CompositionLocalProvider(LocalStrings provides KoStrings) {
            FaithLifeContent(FaithLifeState(life, loading = false), onBack = {}, retry = {})
        }
    }
}

@Preview(widthDp = 844, heightDp = 390)
@Composable
private fun FailedFirstLoadLandscapePreview() {
    AppTheme(darkTheme = false) {
        CompositionLocalProvider(LocalStrings provides KoStrings) {
            FaithLifeContent(FaithLifeState(loading = false, failed = true), onBack = {}, retry = {})
        }
    }
}
