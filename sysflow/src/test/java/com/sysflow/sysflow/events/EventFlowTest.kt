package com.sysflow.sysflow.events

import app.cash.turbine.test
import com.sysflow.sysflow.battery.BatteryPercent
import com.sysflow.sysflow.battery.BatteryState
import com.sysflow.sysflow.battery.event.BatteryEvent
import com.sysflow.sysflow.event.eventsFlow
import com.sysflow.sysflow.network.NetworkState
import com.sysflow.sysflow.network.event.NetworkEvent
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EventFlowTest {

    private val online = NetworkState(isConnected = true, hasInternet = true)
    private val offline = NetworkState(isConnected = false, hasInternet = false)
    private val network = MutableStateFlow(online)
    private val battery = MutableStateFlow(
        BatteryState(
            percent = BatteryPercent.fromRaw(99, 100),
            isCharging = false,
            isPowerSaveMode = false,
        ),
    )

    @Test
    fun `does not emit events on initial subscription`() = runTest {
        eventsFlow(backgroundScope, battery, network).test {
            runCurrent()
            expectNoEvents()
        }
    }

    @Test
    fun `forwards network events`() = runTest {
        network.value = offline
        eventsFlow(backgroundScope, battery, network).test {
            runCurrent()
            expectNoEvents()
            network.value = online
            awaitItem() shouldBe NetworkEvent.NetworkRestored
            expectNoEvents()
        }
    }

    @Test
    fun `forwards battery events`() = runTest {
        eventsFlow(backgroundScope, battery, network).test {
            runCurrent()
            expectNoEvents()
            battery.value = battery.value.copy(isCharging = true)
            awaitItem() shouldBe BatteryEvent.ChargingStarted
            expectNoEvents()
        }
    }

    @Test
    fun `merges battery and network events`() = runTest {
        eventsFlow(backgroundScope, battery, network).test {
            runCurrent()
            expectNoEvents()
            network.value = offline
            awaitItem() shouldBe NetworkEvent.NetworkLost
            battery.value = battery.value.copy(isCharging = true)
            awaitItem() shouldBe BatteryEvent.ChargingStarted
            network.value = online
            awaitItem() shouldBe NetworkEvent.NetworkRestored
            battery.value = battery.value.copy(isCharging = false)
            awaitItem() shouldBe BatteryEvent.ChargingStopped
            expectNoEvents()
        }
    }

    @Test
    fun `does not replay previous events to new subscribers`() = runTest {
        val events = eventsFlow(backgroundScope, battery, network)
        events.test {
            runCurrent()
            network.value = offline
            awaitItem() shouldBe NetworkEvent.NetworkLost

            events.test {
                runCurrent()
                expectNoEvents()
                network.value = online
                awaitItem() shouldBe NetworkEvent.NetworkRestored
            }
            awaitItem() shouldBe NetworkEvent.NetworkRestored
        }
    }

    @Test
    fun `delivers events to all active subscribers`() = runTest {
        val events = eventsFlow(backgroundScope, battery, network)
        events.test {
            events.test {
                runCurrent()
                battery.value = battery.value.copy(isCharging = true)
                awaitItem() shouldBe BatteryEvent.ChargingStarted
            }
            awaitItem() shouldBe BatteryEvent.ChargingStarted
            battery.value = battery.value.copy(isCharging = false)
            awaitItem() shouldBe BatteryEvent.ChargingStopped
        }
    }

    @Test
    fun `stops collecting upstream after subscription timeout`() = runTest {
        val events = eventsFlow(backgroundScope, battery, network)
        runCurrent()
        network.subscriptionCount.value shouldBe 0
        battery.subscriptionCount.value shouldBe 0
        events.test {
            runCurrent()
            network.subscriptionCount.value shouldBe 1
            battery.subscriptionCount.value shouldBe 2
        }

        advanceTimeBy(4_999)
        runCurrent()
        network.subscriptionCount.value shouldBe 1
        battery.subscriptionCount.value shouldBe 2

        advanceTimeBy(1)
        runCurrent()
        network.subscriptionCount.value shouldBe 0
        battery.subscriptionCount.value shouldBe 0
    }

    @Test
    fun `does not emit events for changes made while observation was stopped`() = runTest {
        val events = eventsFlow(backgroundScope, battery, network)
        events.test {
            runCurrent()
            network.subscriptionCount.value shouldBe 1
        }
        advanceTimeBy(5_000)
        runCurrent()
        network.subscriptionCount.value shouldBe 0
        network.value = offline

        events.test {
            runCurrent()
            expectNoEvents()
            network.value = online
            awaitItem() shouldBe NetworkEvent.NetworkRestored
        }
    }
}
