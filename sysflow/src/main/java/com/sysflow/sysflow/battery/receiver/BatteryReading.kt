package com.sysflow.sysflow.battery.receiver

import com.sysflow.sysflow.battery.BatteryPercent

internal data class BatteryReading(
    val percent: BatteryPercent,
    val isCharging: Boolean,
)
