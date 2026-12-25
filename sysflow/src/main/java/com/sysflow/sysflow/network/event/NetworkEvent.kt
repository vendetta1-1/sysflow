package com.sysflow.sysflow.network.event

import com.sysflow.sysflow.event.SystemEvent

interface NetworkEvent : SystemEvent {
    object NetworkLost : NetworkEvent
    object NetworkRestored : NetworkEvent
}
