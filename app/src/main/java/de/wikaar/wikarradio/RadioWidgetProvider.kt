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

class RadioWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateWidget(context, manager, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE) {
            val token = SessionToken(context, ComponentName(context, RadioPlaybackService::class.java))
            val future = MediaController.Builder(context, token).buildAsync()
            future.addListener({
                try {
                    val controller = future.get()
                    if (controller.isPlaying) controller.pause() else controller.play()
                    controller.release()
                } catch (_: Exception) { }
                AppWidgetManager.getInstance(context).updateAppWidget(
                    ComponentName(context, RadioWidgetProvider::class.java),
                    buildViews(context)
                )
            }, MoreExecutors.directExecutor())
        }
    }

    private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
        manager.updateAppWidget(id, buildViews(context))
    }

    private fun buildViews(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.radio_widget)
        val openIntent = Intent(context, MainActivity::class.java)
        val openPending = PendingIntent.getActivity(
            context, 1, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val toggleIntent = Intent(context, RadioWidgetProvider::class.java).setAction(ACTION_TOGGLE)
        val togglePending = PendingIntent.getBroadcast(
            context, 2, toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, openPending)
        views.setOnClickPendingIntent(R.id.widget_play, togglePending)
        views.setTextViewText(R.id.widget_title, "Wikar Radio")
        views.setTextViewText(R.id.widget_subtitle, "Open app to choose a station")
        views.setTextViewText(R.id.widget_play, "▶ / II")
        return views
    }

    companion object {
        const val ACTION_TOGGLE = "de.wikaar.wikarradio.ACTION_WIDGET_TOGGLE"
    }
}
