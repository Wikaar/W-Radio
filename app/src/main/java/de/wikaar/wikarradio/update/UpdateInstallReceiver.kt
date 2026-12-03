package de.wikaar.wikarradio.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import androidx.core.content.IntentCompat
import de.wikaar.wikarradio.appContainer

/** Receives the PackageInstaller session result for a self-update. */
class UpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION) return
        val updater = context.appContainer.updater
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                // Android asks the user to confirm ("Update this app?"): show the system dialog.
                val confirm = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
                if (confirm == null) { updater.onInstallFailed(); return }
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(confirm) }.onFailure { updater.onInstallFailed() }
            }
            PackageInstaller.STATUS_SUCCESS -> Unit // the new version replaces this process
            PackageInstaller.STATUS_FAILURE_ABORTED -> updater.onInstallAborted()
            else -> updater.onInstallFailed()
        }
    }

    companion object {
        const val ACTION = "de.wikaar.wikarradio.UPDATE_INSTALL_STATUS"
    }
}
