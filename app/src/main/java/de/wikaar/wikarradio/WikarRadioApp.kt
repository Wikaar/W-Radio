package de.wikaar.wikarradio

import android.app.Application
import android.content.Context
import de.wikaar.wikarradio.data.AppDatabase
import de.wikaar.wikarradio.data.RadioBrowserApi
import de.wikaar.wikarradio.data.SettingsRepository
import de.wikaar.wikarradio.data.StationRepository
import de.wikaar.wikarradio.playback.PlaybackConnection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first

/** Simple manual dependency container shared by activity, view models, service and widget. */
class AppContainer(context: Context) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val database: AppDatabase = AppDatabase.get(context)
    val settings = SettingsRepository(context)
    val stations = StationRepository(RadioBrowserApi("WikarRadio/${BuildConfig.VERSION_NAME}"))
    val playback = PlaybackConnection(context, appScope) { settings.settings.first().autoplayLast }
}

class WikarRadioApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

val Context.appContainer: AppContainer get() = (applicationContext as WikarRadioApp).container
