/**
 * Vortex Music Project (C) 2026
 *
 * Shared playback intent actions dispatched from active Home Screen widgets and overlays
 * to MusicService. Legacy MusicWidgetReceiver AppWidgetProvider has been removed.
 */

package com.ikyvortex.vortexmusic.widget

object WidgetActions {
    const val ACTION_PLAY_PAUSE = "com.ikyvortex.vortexmusic.widget.PLAY_PAUSE"
    const val ACTION_LIKE = "com.ikyvortex.vortexmusic.widget.LIKE"
    const val ACTION_NEXT = "com.ikyvortex.vortexmusic.widget.NEXT"
    const val ACTION_PREVIOUS = "com.ikyvortex.vortexmusic.widget.PREVIOUS"
    const val ACTION_UPDATE_WIDGET = "com.ikyvortex.vortexmusic.widget.UPDATE_WIDGET"
}
