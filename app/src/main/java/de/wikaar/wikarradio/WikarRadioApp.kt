package de.wikaar.wikarradio

import android.app.Application
import android.content.Context
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.SvgDecoder
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import de.wikaar.wikarradio.data.AppDatabase
import de.wikaar.wikarradio.data.RadioBrowserApi
import de.wikaar.wikarradio.data.SettingsRepository
import de.wikaar.wikarradio.data.StationRepository
import de.wikaar.wikarradio.playback.PlaybackConnection
import de.wikaar.wikarradio.update.AppUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first

/** Simple manual dependency container shared by activity, view models, service and widget. */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val database: AppDatabase = AppDatabase.get(context)
    val settings = SettingsRepository(context)
    val stations = StationRepository(RadioBrowserApi("WikarRadio/${BuildConfig.VERSION_NAME}"))
    val playback = PlaybackConnection(context, appScope) { settings.settings.first().autoplayLast }
    val updater = AppUpdater(context, appScope)
}

class WikarRadioApp : Application(), ImageLoaderFactory {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        restoreAppLanguage(this)
        container = AppContainer(this)
    }

    /**
     * Station logos: SVG support, a browser-like user agent (some sites block unknown clients)
     * and caching even when servers send no-cache headers.
     */
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .components { add(SvgDecoder.Factory()) }
        .okHttpClient {
            OkHttpClient.Builder()
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    chain.proceed(
                        chain.request().newBuilder()
                            .header("User-Agent", "Mozilla/5.0 (Linux; Android ${Build.VERSION.RELEASE}) WikarRadio/${BuildConfig.VERSION_NAME}")
                            .header("Accept", "image/avif,image/webp,image/svg+xml,image/*,*/*;q=0.8")
                            .build()
                    )
                }
                .build()
        }
        .respectCacheHeaders(false)
        .crossfade(true)
        .build()
}

val Context.appContainer: AppContainer get() = (applicationContext as WikarRadioApp).container
