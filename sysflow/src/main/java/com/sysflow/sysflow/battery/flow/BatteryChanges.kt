package com.sysflow.sysflow.battery.flow

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.sysflow.sysflow.battery.BatteryPercent
import com.sysflow.sysflow.battery.receiver.BatteryReading
import com.sysflow.sysflow.battery.receiver.BatteryReceiver
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

internal fun Context.batteryChanges(): Flow<BatteryReading> = callbackFlow {
    val batteryManager = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    trySend(
        BatteryReading(
            percent = BatteryPercent.fromRaw(
                rawLevel = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY),
                scale = 100,
            ),
            isCharging = batteryManager.isCharging,
        ),
    )
    val receiver = BatteryReceiver(
        onReading = { trySend(it) },
    )
    registerReceiver(
        receiver,
        IntentFilter(Intent.ACTION_BATTERY_CHANGED),
    )
    awaitClose { unregisterReceiver(receiver) }
}.distinctUntilChanged()
