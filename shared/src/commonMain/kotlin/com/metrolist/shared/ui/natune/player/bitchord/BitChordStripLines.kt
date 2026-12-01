/*
 * Natune (2026)
 * The strip lines BitChord picks from at random per track.
 * GPL-3.0 License | Contributors: see git history
 */

package com.metrolist.shared.ui.natune.player.bitchord

import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.bitchord_intro_line_1
import com.metrolist.shared.generated.resources.bitchord_intro_line_10
import com.metrolist.shared.generated.resources.bitchord_intro_line_11
import com.metrolist.shared.generated.resources.bitchord_intro_line_12
import com.metrolist.shared.generated.resources.bitchord_intro_line_13
import com.metrolist.shared.generated.resources.bitchord_intro_line_14
import com.metrolist.shared.generated.resources.bitchord_intro_line_15
import com.metrolist.shared.generated.resources.bitchord_intro_line_16
import com.metrolist.shared.generated.resources.bitchord_intro_line_17
import com.metrolist.shared.generated.resources.bitchord_intro_line_18
import com.metrolist.shared.generated.resources.bitchord_intro_line_19
import com.metrolist.shared.generated.resources.bitchord_intro_line_2
import com.metrolist.shared.generated.resources.bitchord_intro_line_20
import com.metrolist.shared.generated.resources.bitchord_intro_line_21
import com.metrolist.shared.generated.resources.bitchord_intro_line_22
import com.metrolist.shared.generated.resources.bitchord_intro_line_23
import com.metrolist.shared.generated.resources.bitchord_intro_line_24
import com.metrolist.shared.generated.resources.bitchord_intro_line_25
import com.metrolist.shared.generated.resources.bitchord_intro_line_26
import com.metrolist.shared.generated.resources.bitchord_intro_line_27
import com.metrolist.shared.generated.resources.bitchord_intro_line_28
import com.metrolist.shared.generated.resources.bitchord_intro_line_29
import com.metrolist.shared.generated.resources.bitchord_intro_line_3
import com.metrolist.shared.generated.resources.bitchord_intro_line_30
import com.metrolist.shared.generated.resources.bitchord_intro_line_31
import com.metrolist.shared.generated.resources.bitchord_intro_line_32
import com.metrolist.shared.generated.resources.bitchord_intro_line_33
import com.metrolist.shared.generated.resources.bitchord_intro_line_34
import com.metrolist.shared.generated.resources.bitchord_intro_line_35
import com.metrolist.shared.generated.resources.bitchord_intro_line_36
import com.metrolist.shared.generated.resources.bitchord_intro_line_37
import com.metrolist.shared.generated.resources.bitchord_intro_line_38
import com.metrolist.shared.generated.resources.bitchord_intro_line_39
import com.metrolist.shared.generated.resources.bitchord_intro_line_4
import com.metrolist.shared.generated.resources.bitchord_intro_line_40
import com.metrolist.shared.generated.resources.bitchord_intro_line_41
import com.metrolist.shared.generated.resources.bitchord_intro_line_42
import com.metrolist.shared.generated.resources.bitchord_intro_line_43
import com.metrolist.shared.generated.resources.bitchord_intro_line_44
import com.metrolist.shared.generated.resources.bitchord_intro_line_45
import com.metrolist.shared.generated.resources.bitchord_intro_line_46
import com.metrolist.shared.generated.resources.bitchord_intro_line_47
import com.metrolist.shared.generated.resources.bitchord_intro_line_48
import com.metrolist.shared.generated.resources.bitchord_intro_line_49
import com.metrolist.shared.generated.resources.bitchord_intro_line_5
import com.metrolist.shared.generated.resources.bitchord_intro_line_50
import com.metrolist.shared.generated.resources.bitchord_intro_line_6
import com.metrolist.shared.generated.resources.bitchord_intro_line_7
import com.metrolist.shared.generated.resources.bitchord_intro_line_8
import com.metrolist.shared.generated.resources.bitchord_intro_line_9
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_1
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_10
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_11
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_12
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_13
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_14
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_15
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_16
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_17
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_18
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_19
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_2
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_20
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_21
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_22
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_23
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_24
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_25
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_26
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_27
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_28
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_29
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_3
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_30
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_31
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_32
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_33
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_34
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_35
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_36
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_37
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_38
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_39
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_4
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_40
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_41
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_42
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_43
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_44
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_45
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_46
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_47
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_48
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_49
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_5
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_50
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_6
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_7
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_8
import com.metrolist.shared.generated.resources.bitchord_lyrics_loading_line_9
import org.jetbrains.compose.resources.StringResource

/** Shown on the strip during the intro, before the first sung line; one picked per track. */
internal val INTRO_LINES: List<StringResource> =
    listOf(
        Res.string.bitchord_intro_line_1,
        Res.string.bitchord_intro_line_2,
        Res.string.bitchord_intro_line_3,
        Res.string.bitchord_intro_line_4,
        Res.string.bitchord_intro_line_5,
        Res.string.bitchord_intro_line_6,
        Res.string.bitchord_intro_line_7,
        Res.string.bitchord_intro_line_8,
        Res.string.bitchord_intro_line_9,
        Res.string.bitchord_intro_line_10,
        Res.string.bitchord_intro_line_11,
        Res.string.bitchord_intro_line_12,
        Res.string.bitchord_intro_line_13,
        Res.string.bitchord_intro_line_14,
        Res.string.bitchord_intro_line_15,
        Res.string.bitchord_intro_line_16,
        Res.string.bitchord_intro_line_17,
        Res.string.bitchord_intro_line_18,
        Res.string.bitchord_intro_line_19,
        Res.string.bitchord_intro_line_20,
        Res.string.bitchord_intro_line_21,
        Res.string.bitchord_intro_line_22,
        Res.string.bitchord_intro_line_23,
        Res.string.bitchord_intro_line_24,
        Res.string.bitchord_intro_line_25,
        Res.string.bitchord_intro_line_26,
        Res.string.bitchord_intro_line_27,
        Res.string.bitchord_intro_line_28,
        Res.string.bitchord_intro_line_29,
        Res.string.bitchord_intro_line_30,
        Res.string.bitchord_intro_line_31,
        Res.string.bitchord_intro_line_32,
        Res.string.bitchord_intro_line_33,
        Res.string.bitchord_intro_line_34,
        Res.string.bitchord_intro_line_35,
        Res.string.bitchord_intro_line_36,
        Res.string.bitchord_intro_line_37,
        Res.string.bitchord_intro_line_38,
        Res.string.bitchord_intro_line_39,
        Res.string.bitchord_intro_line_40,
        Res.string.bitchord_intro_line_41,
        Res.string.bitchord_intro_line_42,
        Res.string.bitchord_intro_line_43,
        Res.string.bitchord_intro_line_44,
        Res.string.bitchord_intro_line_45,
        Res.string.bitchord_intro_line_46,
        Res.string.bitchord_intro_line_47,
        Res.string.bitchord_intro_line_48,
        Res.string.bitchord_intro_line_49,
        Res.string.bitchord_intro_line_50,
    )

/** Shown on the strip while a lyrics lookup is still in flight; one picked per track. */
internal val LYRICS_LOADING_LINES: List<StringResource> =
    listOf(
        Res.string.bitchord_lyrics_loading_line_1,
        Res.string.bitchord_lyrics_loading_line_2,
        Res.string.bitchord_lyrics_loading_line_3,
        Res.string.bitchord_lyrics_loading_line_4,
        Res.string.bitchord_lyrics_loading_line_5,
        Res.string.bitchord_lyrics_loading_line_6,
        Res.string.bitchord_lyrics_loading_line_7,
        Res.string.bitchord_lyrics_loading_line_8,
        Res.string.bitchord_lyrics_loading_line_9,
        Res.string.bitchord_lyrics_loading_line_10,
        Res.string.bitchord_lyrics_loading_line_11,
        Res.string.bitchord_lyrics_loading_line_12,
        Res.string.bitchord_lyrics_loading_line_13,
        Res.string.bitchord_lyrics_loading_line_14,
        Res.string.bitchord_lyrics_loading_line_15,
        Res.string.bitchord_lyrics_loading_line_16,
        Res.string.bitchord_lyrics_loading_line_17,
        Res.string.bitchord_lyrics_loading_line_18,
        Res.string.bitchord_lyrics_loading_line_19,
        Res.string.bitchord_lyrics_loading_line_20,
        Res.string.bitchord_lyrics_loading_line_21,
        Res.string.bitchord_lyrics_loading_line_22,
        Res.string.bitchord_lyrics_loading_line_23,
        Res.string.bitchord_lyrics_loading_line_24,
        Res.string.bitchord_lyrics_loading_line_25,
        Res.string.bitchord_lyrics_loading_line_26,
        Res.string.bitchord_lyrics_loading_line_27,
        Res.string.bitchord_lyrics_loading_line_28,
        Res.string.bitchord_lyrics_loading_line_29,
        Res.string.bitchord_lyrics_loading_line_30,
        Res.string.bitchord_lyrics_loading_line_31,
        Res.string.bitchord_lyrics_loading_line_32,
        Res.string.bitchord_lyrics_loading_line_33,
        Res.string.bitchord_lyrics_loading_line_34,
        Res.string.bitchord_lyrics_loading_line_35,
        Res.string.bitchord_lyrics_loading_line_36,
        Res.string.bitchord_lyrics_loading_line_37,
        Res.string.bitchord_lyrics_loading_line_38,
        Res.string.bitchord_lyrics_loading_line_39,
        Res.string.bitchord_lyrics_loading_line_40,
        Res.string.bitchord_lyrics_loading_line_41,
        Res.string.bitchord_lyrics_loading_line_42,
        Res.string.bitchord_lyrics_loading_line_43,
        Res.string.bitchord_lyrics_loading_line_44,
        Res.string.bitchord_lyrics_loading_line_45,
        Res.string.bitchord_lyrics_loading_line_46,
        Res.string.bitchord_lyrics_loading_line_47,
        Res.string.bitchord_lyrics_loading_line_48,
        Res.string.bitchord_lyrics_loading_line_49,
        Res.string.bitchord_lyrics_loading_line_50,
    )
