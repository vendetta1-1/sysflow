package com.sysflow.sysflow

import android.content.Context
import com.sysflow.sysflow.battery.BatteryState
import com.sysflow.sysflow.battery.flow.batteryFlow
import kotlinx.coroutines.flow.Flow

val Context.sysFlow: SysFlow
    get() = SysFlow(applicationContext)

class SysFlow internal constructor(context: Context) {

    val battery: Flow<BatteryState> = context.batteryFlow()
}
