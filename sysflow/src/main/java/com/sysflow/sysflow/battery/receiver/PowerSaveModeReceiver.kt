package com.sysflow.sysflow.battery.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager

internal class PowerSaveModeReceiver(
    private val onChanged: (Boolean) -> Unit,
    private val isPowerSaveMode: () -> Boolean,
) : BroadcastReceiver() {

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action == PowerManager.ACTION_POWER_SAVE_MODE_CHANGED) {
            onChanged(isPowerSaveMode())
        }
    }
}
