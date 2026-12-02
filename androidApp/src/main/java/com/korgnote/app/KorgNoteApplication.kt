package com.korgnote.app

import android.app.Application
import com.korgnote.app.capture.AndroidDeviceCalendar
import com.korgnote.app.clock.clockNotifier
import com.korgnote.app.capture.CAPTURE_QUEUE
import com.korgnote.app.capture.DeviceCalendar
import com.korgnote.app.capture.CaptureQueueFolder
import com.korgnote.app.capture.CaptureShortcut
import com.korgnote.app.capture.FileCaptureQueueFolder
import com.korgnote.app.data.PersistentSettingsRepository
import com.korgnote.app.data.SettingsRepository
import com.korgnote.app.di.androidNotesFolders
import com.korgnote.app.di.androidReplica
import com.korgnote.app.files.AndroidFileOpener
import com.korgnote.app.files.FileOpener
import com.korgnote.app.di.initKoin
import com.korgnote.app.notifications.AndroidNotificationScheduler
import com.korgnote.app.notifications.NotificationScheduler
import com.korgnote.app.sync.AndroidBackgroundSync
import com.korgnote.app.sync.BackgroundSyncWorker
import com.korgnote.app.viewmodel.BackgroundSync
import com.korgnote.app.viewmodel.ClockNotifier
import com.korgnote.app.widget.AndroidAgendaWidgets
import com.korgnote.app.widget.WidgetPreviews
import com.korgnote.app.widgets.AgendaWidgets
import com.korgnote.app.ui.WallpaperColors
import com.korgnote.app.widget.redrawWidgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.koin.dsl.module
import java.io.File

// Koin must be started exactly once per process. Doing it here (instead of in the Activity) survives
// configuration changes such as screen rotation, which recreate the Activity but not the Application.
class KorgNoteApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val androidModule = module {
            single<SettingsRepository> { PersistentSettingsRepository(this@KorgNoteApplication) }
            androidReplica(this@KorgNoteApplication)
            androidNotesFolders(this@KorgNoteApplication)
            single<NotificationScheduler> { AndroidNotificationScheduler(this@KorgNoteApplication) }
            single<AgendaWidgets> { AndroidAgendaWidgets(this@KorgNoteApplication) }
            single<ClockNotifier> { clockNotifier(this@KorgNoteApplication) }
            single<FileOpener> { AndroidFileOpener(this@KorgNoteApplication) }
            single<BackgroundSync> { AndroidBackgroundSync(this@KorgNoteApplication) }
            single<CaptureQueueFolder> { FileCaptureQueueFolder(File(filesDir, CAPTURE_QUEUE)) }
            single<DeviceCalendar> { AndroidDeviceCalendar(this@KorgNoteApplication) }
        }
        initKoin(extraModules = listOf(androidModule))
        WidgetPreviews.publish(this)
        redrawWidgetsOnColourChange()
        BackgroundSyncWorker.scheduleHourly(this)
        CaptureShortcut.publish(this)
    }

    /**
     * Redraws the widgets in the other colours as soon as Settings saves the choice of the
     * wallpaper's, rather than at their next update, which may be hours away. A widget on screen
     * follows it by itself; one Glance has let go of has to be drawn again.
     */
    private fun redrawWidgetsOnColourChange() {
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            WallpaperColors.on.drop(1).collect {
                redrawWidgets(this@KorgNoteApplication)
                WidgetPreviews.publish(this@KorgNoteApplication)
            }
        }
    }
}
