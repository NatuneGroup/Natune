/*
 * ArchiveTune (2026)
 * © vossgraves — github.com/vossgraves
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * The stream-quality badge — "Lossless", "Hi-Res Lossless", or the codec of a lossy stream — for
 * every Natune player style and the lyrics page. Kotlin Multiplatform port for Natune.
 */

package com.metrolist.shared.ui.natune.kit

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.bitrate_value
import com.metrolist.shared.generated.resources.flamingo_quality_hires_lossless
import com.metrolist.shared.generated.resources.flamingo_quality_lossless
import com.metrolist.shared.generated.resources.flamingo_quality_unverified
import com.metrolist.shared.generated.resources.natune_flamingo_quality_lossless
import com.metrolist.shared.generated.resources.natune_player_graphic_eq
import com.metrolist.shared.playback.LocalPlayerSession
import com.metrolist.shared.ui.utils.rememberFileSizeFormatter
import com.metrolist.shared.youtube.playback.PlaybackResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

enum class StreamQualityTier {
    HI_RES_LOSSLESS,
    LOSSLESS,
    LOSSY,

    /** Declared lossless with no observed evidence; shown as declared, never as Lossless. */
    UNVERIFIED,
}

/**
 * The one classification every quality badge draws from, so the lyrics page and the player page
 * behind it never disagree about the stream they both describe.
 */
@Immutable
data class StreamQuality(
    val tier: StreamQualityTier,
    /** The codec under its display name; what a lossy or unverified stream is labelled with. */
    val codec: String,
) {
    val isLossless: Boolean get() = tier == StreamQualityTier.LOSSLESS || tier == StreamQualityTier.HI_RES_LOSSLESS
}

private val LosslessCodecs = setOf("flac", "alac", "wav", "pcm", "aiff")

private fun codecLabel(
    mimeType: String?,
    codecs: String?,
): String? {
    val codec =
        codecs
            ?.substringBefore(',')
            ?.substringBefore('.')
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: mimeType
                ?.substringAfter('/')
                ?.substringBefore(';')
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
            ?: return null
    return when (codec.lowercase()) {
        "mp4a" -> "AAC"
        "opus" -> "Opus"
        "vorbis" -> "Vorbis"
        "flac" -> "FLAC"
        "alac" -> "ALAC"
        "mpeg", "mp3" -> "MP3"
        "webm" -> "Opus"
        "mp4", "m4a", "aac" -> "AAC"
        else -> codec.uppercase()
    }
}

/**
 * Classifies a resolved stream. The player only knows what the stream declares, so a lossless codec
 * is shown as declared (unverified) rather than as Lossless; everything else is labelled by codec.
 */
fun PlaybackResource.streamQuality(): StreamQuality? {
    val label = codecLabel(mimeType, codecs) ?: return null
    val declaredLossless =
        LosslessCodecs.any { codec ->
            codecs?.contains(codec, ignoreCase = true) == true || mimeType?.contains(codec, ignoreCase = true) == true
        }
    return StreamQuality(if (declaredLossless) StreamQualityTier.UNVERIFIED else StreamQualityTier.LOSSY, label)
}

/** The quality of the stream currently playing, or null when nothing is resolved yet. */
@Composable
fun rememberCurrentStreamQuality(): StreamQuality? {
    val session = LocalPlayerSession.current ?: return null
    val resource = session.currentPlaybackResource.collectAsState().value
    return remember(resource) { resource?.streamQuality() }
}

/** The codec, bitrate and file size of the playing stream, leaving out any it does not report. */
@Composable
fun rememberStreamDetails(): String? {
    val session = LocalPlayerSession.current ?: return null
    val resource = session.currentPlaybackResource.collectAsState().value ?: return null
    val formatSize = rememberFileSizeFormatter()
    val codec = resource.streamQuality()?.codec
    val bitrate = resource.bitrate?.takeIf { it > 0 }?.let { stringResource(Res.string.bitrate_value, it / 1000) }
    val size = resource.contentLengthBytes?.takeIf { it > 0L }?.let(formatSize)
    return listOfNotNull(codec, bitrate, size).joinToString(" • ").takeIf { it.isNotEmpty() }
}

@Composable
fun StreamQuality.label(): String =
    when (tier) {
        StreamQualityTier.HI_RES_LOSSLESS -> stringResource(Res.string.flamingo_quality_hires_lossless)
        StreamQualityTier.LOSSLESS -> stringResource(Res.string.flamingo_quality_lossless)
        StreamQualityTier.LOSSY -> codec
        StreamQualityTier.UNVERIFIED -> stringResource(Res.string.flamingo_quality_unverified, codec)
    }

/**
 * The codec badge every player style shows: a small smooth-cornered pill with the lossless glyph
 * (or an EQ glyph for lossy streams) and the label at low emphasis. [onClick] opens the stream
 * details where a style offers them; without it the badge is a label.
 */
@Composable
fun CodecBadge(
    quality: StreamQuality?,
    modifier: Modifier = Modifier,
    contentColor: Color = LocalContentColor.current,
    onClick: (() -> Unit)? = null,
) {
    if (quality == null) return
    val text = quality.label()
    val lossless = quality.isLossless
    val glow = contentColor.luminance() > 0.5f
    val clickModifier =
        if (onClick == null) {
            Modifier
        } else {
            Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
        }
    Box(
        modifier =
            modifier
                .then(clickModifier)
                .then(if (glow) Modifier.overlayEffect() else Modifier)
                .background(color = contentColor.copy(alpha = 0.08f), shape = FlamingoSmoothCornerShape(5.dp))
                .height(20.dp)
                .padding(horizontal = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter =
                    painterResource(
                        if (lossless) Res.drawable.natune_flamingo_quality_lossless else Res.drawable.natune_player_graphic_eq,
                    ),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.height(if (lossless) 9.dp else 10.dp).alpha(BADGE_ALPHA),
            )
            Spacer(modifier = Modifier.width(5.dp))
            AnimatedContent(
                targetState = text,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "codec-badge",
            ) { shown ->
                Text(
                    text = shown,
                    color = contentColor,
                    modifier = Modifier.alpha(BADGE_ALPHA),
                    fontSize = 11.sp,
                    lineHeight = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** The badge between the timestamps on the lyrics page and in the BitChord and SimpMusic players. */
@Composable
fun LosslessOrStats(
    quality: StreamQuality?,
    modifier: Modifier = Modifier,
    contentColor: Color = Color.White,
    onClick: (() -> Unit)? = null,
) {
    CodecBadge(quality = quality, modifier = modifier, contentColor = contentColor, onClick = onClick)
}

private const val BADGE_ALPHA = 0.45f
