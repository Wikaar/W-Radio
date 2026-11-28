package de.wikaar.wikarradio

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import de.wikaar.wikarradio.data.LastStation
import de.wikaar.wikarradio.data.toMediaItem

class RadioWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        manager.updateAppWidget(ids, buildViews(context))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action != ACTION_TOGGLE) return
        // The controller connects asynchronously; goAsync keeps the process alive until we are done.
        val pending = goAsync()
        val app = context.applicationContext
        val token = SessionToken(app, ComponentName(app, RadioPlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener({
            try {
                val controller = future.get()
                try {
                    if (controller.playWhenReady && controller.mediaItemCount > 0) {
                        controller.pause()
                    } else {
                        // After a restart the player is empty: resume the last played station.
                        if (controller.mediaItemCount == 0) {
                            LastStation.load(app)?.let { controller.setMediaItem(it.toMediaItem()) }
                        }
                        if (controller.mediaItemCount > 0) {
                            controller.seekToDefaultPosition()
                            controller.prepare()
                            controller.play()
                        }
                    }
                } finally {
                    controller.release()
                }
            } catch (_: Exception) {
            } finally {
                updateAll(app)
                pending.finish()
            }
        }, MoreExecutors.directExecutor())
    }

    companion object {
        const val ACTION_TOGGLE = "de.wikaar.wikarradio.ACTION_WIDGET_TOGGLE"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, RadioWidgetProvider::class.java))
            if (ids.isNotEmpty()) manager.updateAppWidget(ids, buildViews(context))
        }

        private fun buildViews(context: Context): RemoteViews {
            val text = localizedContext(context)
            val views = RemoteViews(context.packageName, R.layout.radio_widget)
            val openPending = PendingIntent.getActivity(
                context, 1, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val togglePending = PendingIntent.getBroadcast(
                context, 2, Intent(context, RadioWidgetProvider::class.java).setAction(ACTION_TOGGLE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPending)
            views.setOnClickPendingIntent(R.id.widget_play, togglePending)
            // Playing a song: track on top, station below. Otherwise app name and last station.
            val stationName = LastStation.load(context)?.name?.takeIf { it.isNotBlank() }
            val track = LastStation.track(context)?.takeIf { stationName != null }
            views.setTextViewText(R.id.widget_title, track ?: text.getString(R.string.app_name))
            views.setTextViewText(R.id.widget_subtitle, stationName ?: text.getString(R.string.widget_hint))
            views.setContentDescription(R.id.widget_play, text.getString(R.string.action_play_pause))
            return views
        }
    }
}
