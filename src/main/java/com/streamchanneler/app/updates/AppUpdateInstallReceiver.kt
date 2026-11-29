// TODO: Validate
package com.streamchanneler.app.updates

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build

// TODO: Validate
/** Receives the result of the install session that [AppUpdater] commits. */
class AppUpdateInstallReceiver : BroadcastReceiver() {
    // TODO: Validate
    override fun onReceive(context: Context, installResultIntent: Intent) {
        when (installResultIntent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val installConfirmationIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    installResultIntent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    installResultIntent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                installConfirmationIntent?.let {
                    context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
            PackageInstaller.STATUS_SUCCESS -> AppUpdater.showAppUpdateState(AppUpdateState.UpToDate)
            PackageInstaller.STATUS_FAILURE_ABORTED -> AppUpdater.showAppUpdateState(AppUpdateState.Failed("Update canceled"))
            else -> AppUpdater.showAppUpdateState(
                AppUpdateState.Failed(
                    installResultIntent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "The update wasn't installed",
                ),
            )
        }
    }
}
