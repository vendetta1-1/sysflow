package com.sysflow.sysflow

import android.content.Context
import com.sysflow.sysflow.battery.BatteryState
import com.sysflow.sysflow.battery.flow.batteryFlow
import com.sysflow.sysflow.event.SystemEvent
import com.sysflow.sysflow.event.eventsFlow
import com.sysflow.sysflow.network.NetworkState
import com.sysflow.sysflow.network.flow.networkFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

val Context.sysFlow: SysFlow
    get() = SysFlow.get(this)

class SysFlow internal constructor(
    context: Context,
    private val scope: CoroutineScope,
) {

    val battery: StateFlow<BatteryState> = context.batteryFlow(scope)

    val network: StateFlow<NetworkState> = context.networkFlow(scope)

    val events: SharedFlow<SystemEvent> = eventsFlow(
        scope = scope,
        battery = battery,
        network = network,
    )

    companion object {
        @Volatile
        private var instance: SysFlow? = null

        internal fun get(context: Context): SysFlow =
            instance ?: synchronized(this) {
                instance ?: SysFlow(
                    context = context.applicationContext,
                    scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob()),
                ).also { instance = it }
            }
    }
}
