/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.widget

import com.metrolist.shared.widget.WidgetKind

class TurntableWidgetReceiver : PlayerWidgetReceiver(WidgetKind.TURNTABLE) {
    companion object {
        const val ACTION_TURNTABLE_PLAY_PAUSE = "app.natune.widget.TURNTABLE_PLAY_PAUSE"
        const val ACTION_TURNTABLE_NEXT = "app.natune.widget.TURNTABLE_NEXT"
        const val ACTION_TURNTABLE_PREVIOUS = "app.natune.widget.TURNTABLE_PREVIOUS"
        const val ACTION_UPDATE_TURNTABLE_WIDGET = "app.natune.widget.UPDATE_TURNTABLE_WIDGET"
    }
}
