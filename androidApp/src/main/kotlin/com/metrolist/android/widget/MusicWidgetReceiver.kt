/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.widget

import com.metrolist.shared.widget.WidgetKind

class MusicWidgetReceiver : PlayerWidgetReceiver(WidgetKind.MUSIC) {
    companion object {
        const val ACTION_PLAY_PAUSE = "app.natune.widget.PLAY_PAUSE"
        const val ACTION_LIKE = "app.natune.widget.LIKE"
        const val ACTION_NEXT = "app.natune.widget.NEXT"
        const val ACTION_PREVIOUS = "app.natune.widget.PREVIOUS"
        const val ACTION_SHUFFLE = "app.natune.widget.SHUFFLE"
        const val ACTION_REPEAT = "app.natune.widget.REPEAT"
        const val ACTION_UPDATE_WIDGET = "app.natune.widget.UPDATE_WIDGET"
    }
}
