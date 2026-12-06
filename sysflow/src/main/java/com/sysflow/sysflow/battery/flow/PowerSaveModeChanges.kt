package com.sysflow.sysflow.battery.flow

import android.content.Context
import android.content.IntentFilter
import android.os.PowerManager
import com.sysflow.sysflow.battery.receiver.PowerSaveModeReceiver
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

internal fun Context.powerSaveModeChanges(): Flow<Boolean> = callbackFlow<Boolean> {
    val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
    trySend(powerManager.isPowerSaveMode)
    val receiver = PowerSaveModeReceiver(
        onChanged = { trySend(it) },
        isPowerSaveMode = powerManager::isPowerSaveMode,
    )
    registerReceiver(
        receiver,
        IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
    )
    awaitClose { unregisterReceiver(receiver) }
}.distinctUntilChanged()
