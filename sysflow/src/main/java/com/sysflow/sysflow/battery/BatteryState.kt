package com.sysflow.sysflow.battery

data class BatteryState(
    val percent: BatteryPercent,
    val isCharging: Boolean,
    val isPowerSaveMode: Boolean,
)
