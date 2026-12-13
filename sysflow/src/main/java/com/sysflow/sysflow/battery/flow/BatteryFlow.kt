package com.sysflow.sysflow.battery.flow

import android.content.Context
import android.os.BatteryManager
import android.os.PowerManager
import com.sysflow.sysflow.battery.BatteryPercent
import com.sysflow.sysflow.battery.BatteryState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

internal fun Context.batteryFlow(
    scope: CoroutineScope,
): StateFlow<BatteryState> = combine(
    batteryChanges(),
    powerSaveModeChanges(),
) { battery, powerSaveMode ->
    BatteryState(
        percent = battery.percent,
        isCharging = battery.isCharging,
        isPowerSaveMode = powerSaveMode,
    )
}.stateIn(
    scope = scope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = readBatteryState(),
)

private fun Context.readBatteryState(): BatteryState {
    val batteryManager = getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
    return BatteryState(
        percent = BatteryPercent.fromRaw(
            rawLevel = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY),
            scale = 100,
        ),
        isCharging = batteryManager.isCharging,
        isPowerSaveMode = powerManager.isPowerSaveMode,
    )
}
