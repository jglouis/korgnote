package com.korgnote.app.widget

import android.content.Context
import android.os.Build
import androidx.core.content.edit
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.korgnote.app.ui.WallpaperColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Hands the launcher a picture of each widget, drawn by the widget itself on made-up entries, for its
 * widget picker (Android 15 and on; before, the picker has the layouts the widgets' info names).
 *
 * Android allows only a few of these an hour, so once per version of the app, language of the
 * phone and choice of colours (the app's or the wallpaper's): the pictures change with none of them
 * otherwise.
 */
object WidgetPreviews {
    private const val PREFS = "korgnote_widget_previews"
    private const val KEY_PUBLISHED = "published"

    fun publish(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        val app = context.applicationContext
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val version = app.packageManager.getPackageInfo(app.packageName, 0).longVersionCode
        val colours = if (WallpaperColors.on.value) "wallpaper" else "app"
        val published = "$version ${app.resources.configuration.locales[0].toLanguageTag()} $colours"
        if (prefs.getString(KEY_PUBLISHED, null) == published) return
        CoroutineScope(Dispatchers.Default).launch {
            val manager = GlanceAppWidgetManager(app)
            val results = try {
                listOf(
                    manager.setWidgetPreviews(AgendaWidgetReceiver::class),
                    manager.setWidgetPreviews(CalendarWidgetReceiver::class),
                )
            } catch (t: Throwable) {
                if (t is CancellationException) throw t
                println("[DEBUG_LOG][WidgetPreviews] Failed: ${t.message}")
                null
            }
            // Rate limited, or failed: tried again the next time the app starts.
            if (results?.all { it == GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS } == true) {
                prefs.edit { putString(KEY_PUBLISHED, published) }
            }
        }
    }
}
