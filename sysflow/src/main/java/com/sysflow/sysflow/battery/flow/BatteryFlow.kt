package com.sysflow.sysflow.battery.flow

import android.content.Context
import com.sysflow.sysflow.battery.BatteryState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

internal fun Context.batteryFlow(): Flow<BatteryState> = combine(
    batteryChanges(),
    powerSaveModeChanges(),
) { battery, powerSaveMode ->
    BatteryState(
        percent = battery.percent,
        isCharging = battery.isCharging,
        isEconomy = powerSaveMode,
    )
}.distinctUntilChanged()
