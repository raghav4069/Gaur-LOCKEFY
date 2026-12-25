package com.gaur.lockify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

/** Restores the user's explicitly enabled AOD after a device reboot. */
class AodBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val enabled = context.getSharedPreferences("lockify", Context.MODE_PRIVATE)
            .getBoolean("aod_enabled", false)
        if (!enabled) return
        val service = Intent(context, AodService::class.java).setAction(AodService.ACTION_START)
        if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(service)
        else context.startService(service)
    }
}
