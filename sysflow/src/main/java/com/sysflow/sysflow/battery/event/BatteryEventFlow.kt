package com.sysflow.sysflow.battery.event

import com.sysflow.sysflow.battery.BatteryState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge

internal fun batteryEventFlow(
    battery: StateFlow<BatteryState>,
): Flow<BatteryEvent> = merge(
    flows = arrayOf(
        onChargingChanged(battery),
        onPowerSaveModeChanged(battery),
    ),
)

private fun onChargingChanged(
    battery: StateFlow<BatteryState>,
): Flow<BatteryEvent> = battery
    .map { it.isCharging }
    .distinctUntilChanged()
    .drop(1)
    .map { isCharging ->
        if (isCharging) BatteryEvent.ChargingStarted else BatteryEvent.ChargingStopped
    }

private fun onPowerSaveModeChanged(
    battery: StateFlow<BatteryState>,
): Flow<BatteryEvent> = battery
    .map { it.isPowerSaveMode }
    .distinctUntilChanged()
    .drop(1)
    .map { isPowerSaveMode ->
        if (isPowerSaveMode) BatteryEvent.PowerSaveModeEnabled else BatteryEvent.PowerSaveModeDisabled
    }
