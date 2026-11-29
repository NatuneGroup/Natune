/*
 * Natune KMP (2026)
 * Ported from Natune/ArchiveTune (© Rukamori, © vossgraves, GPL-3.0) and BitChord (GPL-3.0).
 * Multiplatform Natune Home Feed designs: EXPRESSIVE, BITCHORD, MUZO, CLASSIC, plus shared
 * atmosphere backdrop, welcome header, hero cards, playing-bars indicator, and shimmer blocks.
 */

package com.metrolist.shared.ui.natune.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.natune_home_headline_line1
import com.metrolist.shared.generated.resources.natune_home_headline_line2
import com.metrolist.shared.generated.resources.natune_home_welcome_anonymous
import com.metrolist.shared.generated.resources.natune_home_welcome_user
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.settings.NatuneHomeScreenStyle
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.natune.glass.glassAwareCardBorder
import com.metrolist.shared.ui.natune.glass.glassAwareCardColor
import com.metrolist.shared.ui.theme.mochyInterFontFamily
import org.jetbrains.compose.resources.stringResource

val BitChordPageGutter = 16.dp
val BitChordShelfCardWidth = 150.dp
val BitChordShelfCardCorner = 12.dp
val BitChordShelfCardSpacing = 14.dp
val BitChordShelfBottomSpacing = 26.dp
const val BIT_CHORD_HERO_CARD_RATIO = 0.92f
val BitChordHeroCardCorner = 18.dp
val BitChordPlayingAccent = Color(0xFFFB4A62)

fun bitChordHeroCardWidth(available: Dp): Dp = (available * 0.70f).coerceAtMost(320.dp)

fun Modifier.bitChordThumbnailBorder(shape: Shape): Modifier =
    drawWithCache {
        val borderPx = 1.dp.toPx()
        val outline = shape.createOutline(size, layoutDirection, this)
        onDrawWithContent {
            drawContent()
            drawOutline(outline, Color.White.copy(alpha = 0.15f), style = Stroke(borderPx))
        }
    }

/**
 * Muzo-style multi-orb atmospheric backdrop behind the Home screen.
 */
@Composable
fun NatuneHomeAtmosphereBackground(
    modifier: Modifier = Modifier,
    subtle: Boolean = false,
) {
    val style = Settings.shared.natuneHomeScreenStyle
    if (style == NatuneHomeScreenStyle.METROLIST || style == NatuneHomeScreenStyle.CLASSIC) return
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val base = MaterialTheme.colorScheme.surface
    val glow =
        if (subtle && dark) {
            0.18f
        } else if (dark) {
            0.22f
        } else {
            0.12f
        }
    val topWashAlpha = if (dark) 0.12f else 0.42f

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(base)
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val violet = Color(0xFF7B4DFF)
                    val teal = Color(0xFF00B8A9)
                    val coral = Color(0xFFED5564)
                    val topWash =
                        Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = topWashAlpha), Color.Transparent),
                            startY = 0f,
                            endY = if (dark) h * 0.22f else h * 0.16f,
                        )
                    val violetBrush =
                        Brush.radialGradient(
                            colors = listOf(violet.copy(alpha = glow), Color.Transparent),
                            center = Offset(w * 0.10f, h * 0.12f),
                            radius = w * 0.85f,
                        )
                    val tealBrush =
                        Brush.radialGradient(
                            colors = listOf(teal.copy(alpha = glow * 0.8f), Color.Transparent),
                            center = Offset(w * 0.96f, h * 0.30f),
                            radius = w * 0.75f,
                        )
                    val coralBrush =
                        Brush.radialGradient(
                            colors = listOf(coral.copy(alpha = glow * 0.7f), Color.Transparent),
                            center = Offset(w * 0.18f, h * 0.86f),
                            radius = w * 0.80f,
                        )
                    onDrawBehind {
                        drawRect(violetBrush)
                        drawRect(tealBrush)
                        drawRect(coralBrush)
                        drawRect(topWash)
                    }
                },
    )
}

/**
 * Greeting / welcome headline rendered at the top of Muzo, Expressive, and BitChord home feeds.
 */
@Composable
fun NatuneHomeWelcomeHeader(
    accountName: String,
    modifier: Modifier = Modifier,
) {
    val settings = Settings.shared
    if (!settings.natuneHomeShowGreeting) return
    val style = settings.natuneHomeScreenStyle
    if (style == NatuneHomeScreenStyle.METROLIST) return

    val customGreeting = settings.natuneHomeGreetingText.trim()
    val displayName = accountName.trim()
    val small = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
    val headline = MaterialTheme.colorScheme.onSurface
    val gutter = if (style == NatuneHomeScreenStyle.MUZO) 20.dp else BitChordPageGutter

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = gutter)
                .padding(top = 10.dp, bottom = 14.dp),
    ) {
        Text(
            text =
                when {
                    customGreeting.isNotEmpty() -> customGreeting
                    displayName.isNotBlank() -> stringResource(Res.string.natune_home_welcome_user, displayName)
                    else -> stringResource(Res.string.natune_home_welcome_anonymous)
                },
            fontFamily = mochyInterFontFamily(),
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = small,
        )
        if (style == NatuneHomeScreenStyle.MUZO || style == NatuneHomeScreenStyle.EXPRESSIVE) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(Res.string.natune_home_headline_line1),
                fontFamily = mochyInterFontFamily(),
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                lineHeight = 35.sp,
                color = headline,
            )
            Text(
                text = stringResource(Res.string.natune_home_headline_line2),
                fontFamily = mochyInterFontFamily(),
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                lineHeight = 35.sp,
                color = headline,
            )
        }
    }
}

@Composable
fun NatuneSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = BitChordPageGutter, vertical = 8.dp),
    ) {
        Text(
            text = title,
            fontFamily = mochyInterFontFamily(),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                fontFamily = mochyInterFontFamily(),
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

/**
 * Animated 3-bar active-track indicator ported from BitChord.
 */
@Composable
fun BitChordPlayingBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    color: Color = BitChordPlayingAccent,
) {
    val transition = if (isPlaying) rememberInfiniteTransition(label = "BitChordPlayingBars") else null
    val bars =
        (0..2).map { index ->
            transition
                ?.animateFloat(
                    initialValue = 0.35f,
                    targetValue = 1f,
                    animationSpec =
                        infiniteRepeatable(
                            animation =
                                keyframes {
                                    durationMillis = 520 + index * 130
                                    0.38f at 0
                                    1f at (durationMillis / 2)
                                    0.52f at durationMillis
                                },
                            repeatMode = RepeatMode.Restart,
                        ),
                    label = "bar$index",
                )?.value ?: 0.55f
        }
    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        bars.forEach { scale ->
            Box(
                modifier =
                    Modifier
                        .width(3.dp)
                        .height(14.dp)
                        .graphicsLayer {
                            scaleY = scale
                            transformOrigin =
                                androidx.compose.ui.graphics
                                    .TransformOrigin(0.5f, 1f)
                        }.clip(RoundedCornerShape(2.dp))
                        .background(color),
            )
        }
    }
}

/**
 * BitChord / Expressive hero carousel row displayed at the top of Natune Home feeds.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NatuneHeroCarouselRow(
    items: List<YTItem>,
    activeMediaId: String?,
    isPlaying: Boolean,
    onItemClick: (YTItem) -> Unit,
    onItemLongClick: (YTItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty() || !Settings.shared.natuneHomeShowHeroCard) return
    val style = Settings.shared.natuneHomeScreenStyle
    if (style == NatuneHomeScreenStyle.METROLIST) return

    val cardShape = RoundedCornerShape(BitChordHeroCardCorner)
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val heroWidth = bitChordHeroCardWidth(maxWidth)
        LazyRow(
            contentPadding = PaddingValues(horizontal = BitChordPageGutter),
            horizontalArrangement = Arrangement.spacedBy(BitChordShelfCardSpacing),
        ) {
            items(items.take(8), key = { "natune_hero_${it.id}" }) { item ->
                val active = activeMediaId == item.id
                val subtitle =
                    when (item) {
                        is SongItem -> item.artists.joinToString(", ") { it.name }
                        is AlbumItem -> item.artists?.joinToString(", ").orEmpty()
                        is PlaylistItem -> item.author?.name.orEmpty()
                        is ArtistItem -> ""
                        else -> ""
                    }
                Box(
                    modifier =
                        Modifier
                            .width(heroWidth)
                            .aspectRatio(BIT_CHORD_HERO_CARD_RATIO)
                            .clip(cardShape)
                            .background(glassAwareCardColor())
                            .glassAwareCardBorder(cardShape)
                            .bitChordThumbnailBorder(cardShape)
                            .combinedClickable(
                                onClick = { onItemClick(item) },
                                onLongClick = { onItemLongClick(item) },
                            ),
                ) {
                    AsyncImage(
                        model = item.thumbnail,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        0.48f to Color.Transparent,
                                        1f to Color.Black.copy(alpha = 0.82f),
                                    ),
                                ),
                    )
                    if (active) {
                        Surface(
                            modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.56f),
                        ) {
                            Box(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                BitChordPlayingBars(isPlaying = isPlaying)
                            }
                        }
                    }
                    Row(
                        modifier =
                            Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(14.dp),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                fontFamily = mochyInterFontFamily(),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (subtitle.isNotBlank()) {
                                Text(
                                    text = subtitle,
                                    fontFamily = mochyInterFontFamily(),
                                    fontSize = 13.sp,
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = MetrolistIcons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Metric-matched shimmer placeholder block ported from BitChord.
 */
@Composable
fun NatuneHomeShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
) {
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight =
        MaterialTheme.colorScheme.onSurfaceVariant
            .copy(alpha = 0.16f)
            .compositeOver(base)
    val transition = rememberInfiniteTransition(label = "natuneHomeShimmer")
    val sweep by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "shimmerSweep",
    )
    Box(
        modifier =
            modifier
                .clip(shape)
                .drawWithCache {
                    onDrawBehind {
                        val width = size.width.coerceAtLeast(1f)
                        val startX = sweep * width
                        drawRect(
                            Brush.linearGradient(
                                colors = listOf(base, highlight, base),
                                start = Offset(startX - width * 0.5f, 0f),
                                end = Offset(startX + width * 0.5f, size.height),
                            ),
                        )
                    }
                },
    )
}
