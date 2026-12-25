package com.sysflow.sysflow.battery.event

import com.sysflow.sysflow.event.SystemEvent

sealed interface BatteryEvent : SystemEvent {
    object ChargingStarted : BatteryEvent
    object ChargingStopped : BatteryEvent
    object PowerSaveModeEnabled : BatteryEvent
    object PowerSaveModeDisabled : BatteryEvent
}
