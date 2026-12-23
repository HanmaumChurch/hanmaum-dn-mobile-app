package com.hanmaum.dn.mobile.features.faithlife.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hanmaum.dn.mobile.core.i18n.FaithMinistry
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme
import com.hanmaum.dn.mobile.core.presentation.theme.FaithLifeDaylight
import com.hanmaum.dn.mobile.core.presentation.theme.typography
import com.hanmaum.dn.mobile.features.faithlife.domain.model.Growth
import hanmaumdnapp.composeapp.generated.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class Model(
    val miniature: DrawableResource,
    val standing: DrawableResource = miniature,
    // Transparent pixels below the feet, in the 54-unit display slot.
    val bottomInset: Int = 2,
)

// Names from the current catalog and earlier assignment records.
private val models = mapOf(
    FaithMinistry.MEDIA to Model(Res.drawable.faith_camera, Res.drawable.faith_tripod),
    FaithMinistry.PLANNING to Model(Res.drawable.faith_calendar, bottomInset = 4),
    FaithMinistry.DEVELOPMENT to Model(Res.drawable.faith_laptop, Res.drawable.faith_desk),
    FaithMinistry.CARPOOL to Model(Res.drawable.faith_car),
    FaithMinistry.OUTREACH to Model(Res.drawable.faith_poster, Res.drawable.faith_banner, bottomInset = 1),
    FaithMinistry.REFUGE to Model(Res.drawable.faith_refuge, bottomInset = 5),
    FaithMinistry.CHOIR to Model(Res.drawable.faith_choir, Res.drawable.faith_choir_stand, bottomInset = 1),
    FaithMinistry.WORSHIP to Model(Res.drawable.faith_guitar, Res.drawable.faith_guitar_stand, bottomInset = 4),
    FaithMinistry.USHERS to Model(Res.drawable.faith_directions, bottomInset = 1),
    FaithMinistry.NEWCOMERS to Model(Res.drawable.faith_door, bottomInset = 1),
    FaithMinistry.TRAINING to Model(Res.drawable.faith_roster, Res.drawable.faith_easel),
)

private data class Plant(val image: DrawableResource, val width: Int, val height: Int)
private val plants = mapOf(
    Growth.SEED to Plant(Res.drawable.faith_seed, 46, 36),
    Growth.SPROUT to Plant(Res.drawable.faith_sprout, 80, 63),
    Growth.YOUNG to Plant(Res.drawable.faith_young, 126, 145),
    Growth.MATURE to Plant(Res.drawable.faith_mature, 184, 197),
)

private val matureFlowers = listOf(
    Spot(131, 197, 12), Spot(145, 171, 10), Spot(159, 207, 10), Spot(164, 146, 12),
    Spot(183, 162, 10), Spot(186, 114, 9), Spot(202, 130, 12), Spot(216, 116, 9),
    Spot(235, 149, 11), Spot(255, 164, 10), Spot(231, 195, 11), Spot(273, 186, 9),
)
private val youngFlowers = listOf(Spot(157, 205, 11), Spot(190, 163, 11), Spot(205, 175, 9), Spot(226, 214, 11))
private val matureFruit = listOf(Spot(124, 188, 16), Spot(171, 211, 17), Spot(211, 154, 16), Spot(253, 209, 17))
private val youngFruit = listOf(Spot(161, 216, 14), Spot(199, 186, 14), Spot(233, 227, 14))

@Composable
internal fun FaithIsland(state: FaithLifeState) {
    val life = state.life
    val active = life?.active.orEmpty()
    val past = life?.past.orEmpty()
    val daisies = life?.daisies == true
    val plant = plants.getValue(state.stage)
    val colors = DnTheme.colors
    val seed = rememberSaveable { Random.nextInt() }
    val layout = remember(seed, active.size, daisies) {
        islandLayout(seed, active.size, daisies)
    }
    // Give the years at the top of the arc room above the mature canopy.
    val skyInset = if (state.stage == Growth.MATURE && past.isNotEmpty()) 22 else 0
    BoxWithConstraints(
        Modifier.widthIn(max = 520.dp).fillMaxWidth().aspectRatio(393f / (448 + skyInset)),
    ) {
        val unit = maxWidth / 393
        @Composable
        fun clay(
            image: DrawableResource,
            spot: Spot,
            height: Int = spot.size,
            label: String? = null,
        ) {
            Image(
                painterResource(image), label,
                Modifier.offset(unit * (spot.x - spot.size / 2f), unit * (skyInset + spot.bottom - height))
                    .size(unit * spot.size, unit * height),
                alignment = Alignment.BottomCenter,
            )
        }

        val shadow = if (colors.isDark) colors.mediaBackdrop else FaithLifeDaylight.islandShadow
        Canvas(Modifier.matchParentSize()) {
            val center = Offset(size.width / 2, (unit * (skyInset + 430)).toPx())
            val radius = (unit * 96).toPx()
            withTransform({ scale(1f, .12f, center) }) {
                drawCircle(
                    Brush.radialGradient(listOf(shadow.copy(alpha = .29f), shadow.copy(alpha = 0f)), center, radius),
                    radius, center,
                )
            }
        }
        clay(Res.drawable.faith_island, Spot(196, 417, 354), 194)
        // Set the roots behind the foreground miniature, centered on the island.
        // Canopy rewards share this offset, while ground decorations stay on the island.
        Box(Modifier.matchParentSize().offset(y = unit * -32)) {
            clay(plant.image, Spot(196, 285, plant.width), plant.height)
            if (life?.flowers == true) {
                val spots = if (state.stage == Growth.MATURE) matureFlowers else youngFlowers
                spots.forEachIndexed { i, point ->
                    clay(if (i % 2 == 0) Res.drawable.faith_cream else Res.drawable.faith_peach, point)
                }
            }
            if (life?.fruit == true) {
                val spots = if (state.stage == Growth.MATURE) matureFruit else youngFruit
                spots.forEachIndexed { i, point ->
                    clay(if (i == 1) Res.drawable.faith_apricot else Res.drawable.faith_apple, point)
                }
            }
        }
        layout.daisies.forEach { clay(Res.drawable.faith_daisy, it) }

        active.forEachIndexed { index, term ->
            val team = FaithMinistry.from(term.name)
            val label = team?.label(LocalStrings.current) ?: term.name
            val model = models[team]
            val foot = layout.ministries[index]
            if (team == FaithMinistry.CARPOOL) {
                ParkedCar(
                    label,
                    Modifier.offset(unit * (foot.x - foot.size / 2f), unit * (skyInset + foot.bottom - foot.size))
                        .size(unit * foot.size),
                )
                return@forEachIndexed
            }
            val base = foot.bottom - (model?.bottomInset ?: 2) - 2
            Canvas(Modifier.offset(unit * (foot.x - 22), unit * (skyInset + base - 5)).size(unit * 44, unit * 10)) {
                // A soft, flat contact shadow follows the grass plane.
                repeat(6) { layer ->
                    val inset = layer * .05f
                    drawOval(
                        color = colors.mediaBackdrop.copy(alpha = .08f),
                        topLeft = Offset(size.width * inset, size.height * inset),
                        size = Size(size.width * (1 - 2 * inset), size.height * (1 - 2 * inset)),
                    )
                }
            }
            clay(model?.standing ?: Res.drawable.faith_heart, foot, label = label)
        }

        val count = past.size
        past.forEachIndexed { index, term ->
            val team = FaithMinistry.from(term.name)
            val label = team?.label(LocalStrings.current) ?: term.name
            val end = term.endDate ?: return@forEachIndexed
            val angle = remember(count, index) { if (count == 1) PI / 2 else PI * index / (count - 1) }
            Column(
                Modifier.offset(unit * (164.5f - 156f * cos(angle).toFloat()), unit * (149f - 138f * sin(angle).toFloat()))
                    .width(unit * 64),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painterResource(models[team]?.miniature ?: Res.drawable.faith_heart),
                    label, Modifier.size(unit * 38), contentScale = ContentScale.Fit,
                )
                Text(
                    end.year.toString(), color = colors.textPrimary,
                    style = DnTheme.typography.captionStrong, textAlign = TextAlign.Center,
                )
            }
        }
    }
}

// The car is drawn in three-quarter view. Keep the two tire contacts and the
// chassis shadow in the same local coordinates as the 125 × 125 artwork.
@Composable
private fun ParkedCar(label: String, modifier: Modifier) {
    val ink = DnTheme.colors.mediaBackdrop
    BoxWithConstraints(modifier) {
        // Compensate for the transparent lower margin so the front wheel rests on the spot.
        Box(Modifier.fillMaxSize().offset(y = maxHeight * .11f).rotate(-8f)) {
            Canvas(Modifier.matchParentSize()) {
                val scale = size.width / 125f
                fun shadow(x: Float, y: Float, width: Float, height: Float, alpha: Float) {
                    val center = Offset(x * scale, y * scale)
                    withTransform({
                        scale(1f, height / width, center)
                    }) {
                        val radius = width * scale / 2f
                        drawCircle(
                            Brush.radialGradient(listOf(ink.copy(alpha = alpha), Color.Transparent), center, radius),
                            radius, center,
                        )
                    }
                }
                shadow(64f, 90f, 128f, 46f, .62f)
                shadow(22f, 89f, 36f, 11f, .78f)
                shadow(63f, 106f, 40f, 12f, .82f)
            }
            Image(painterResource(Res.drawable.faith_car), label, Modifier.fillMaxSize())
        }
    }
}
