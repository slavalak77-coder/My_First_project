package com.vicwork.obd2tg

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Re-arm the periodic scan after a reboot (if auto-send was enabled). */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED && Store.enabled(context)) {
            UploadWorker.schedule(context)
        }
    }
}
