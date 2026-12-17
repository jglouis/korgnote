package com.korgnote.app.capture

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import androidx.core.content.pm.ShortcutManagerCompat
import com.korgnote.androidapp.R

/** The folder in the app's files where captures wait; left out of backups with the notes. */
const val CAPTURE_QUEUE = "capture-queue"

/**
 * "Capture" in the launcher's long-press menu: an empty capture sheet, to type something down
 * without opening the notes. Published from the code rather than declared, since a declared one must
 * name the package, and the debug build's is not the release's.
 */
object CaptureShortcut {
    const val ACTION = "com.korgnote.app.CAPTURE"

    /** The sheet opened on the phone's calendar, to capture one of its events. */
    const val ACTION_EVENT = "com.korgnote.app.CAPTURE_EVENT"

    private const val ID = "capture"
    private const val ID_EVENT = "capture-event"

    /**
     * Tells the launcher that the shortcut opening the sheet with [action] was used, which is what
     * it orders and suggests shortcuts by. Any other action is not a shortcut's, and says nothing.
     */
    fun reportUsed(context: Context, action: String?) {
        val id = when (action) {
            ACTION -> ID
            ACTION_EVENT -> ID_EVENT
            else -> return
        }
        // As for publishing: a launcher that refuses costs the user the ranking, not the capture.
        val _ = runCatching { ShortcutManagerCompat.reportShortcutUsed(context, id) }
    }

    fun publish(context: Context) {
        val manager = context.getSystemService(ShortcutManager::class.java) ?: return
        fun shortcut(id: String, short: Int, long: Int, action: String) = ShortcutInfo.Builder(context, id)
            .setShortLabel(context.getString(short))
            .setLongLabel(context.getString(long))
            .setIcon(Icon.createWithResource(context, R.mipmap.ic_launcher))
            .setIntent(Intent(action, null, context, CaptureActivity::class.java))
            .build()
        val shortcuts = listOf(
            shortcut(ID, R.string.capture_shortcut_short, R.string.capture_shortcut_long, ACTION),
            shortcut(ID_EVENT, R.string.capture_event_shortcut_short, R.string.capture_event_shortcut_long, ACTION_EVENT),
        )
        // A launcher that refuses shortcuts costs the user the shortcut, not the app.
        val _ = runCatching { manager.dynamicShortcuts = shortcuts }
    }
}
