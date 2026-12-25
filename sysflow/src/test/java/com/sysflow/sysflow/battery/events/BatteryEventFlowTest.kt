package com.sysflow.sysflow.battery.events

import app.cash.turbine.test
import com.sysflow.sysflow.battery.BatteryPercent
import com.sysflow.sysflow.battery.BatteryState
import com.sysflow.sysflow.battery.event.BatteryEvent
import com.sysflow.sysflow.battery.event.batteryEventFlow
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class BatteryEventFlowTest {

    @Test
    fun `does not emit events on initial battery state`() = runTest {
        val battery = MutableStateFlow(
            BatteryState(
                percent = BatteryPercent.fromRaw(100, 100),
                isCharging = true,
                isPowerSaveMode = false,
            ),
        )
        batteryEventFlow(battery).test {
            advanceTimeBy(1000.milliseconds)
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `emits ChargingStarted when charging starts`() = runTest {
        val battery = MutableStateFlow(
            BatteryState(
                percent = BatteryPercent.fromRaw(99, 100),
                isCharging = false,
                isPowerSaveMode = false,
            ),
        )
        batteryEventFlow(battery).test {
            expectNoEvents()
            battery.value = BatteryState(
                percent = BatteryPercent.fromRaw(99, 100),
                isCharging = true,
                isPowerSaveMode = false,
            )
            awaitItem() shouldBe BatteryEvent.ChargingStarted
            expectNoEvents()
        }
    }

    @Test
    fun `emits ChargingStopped when charging stops`() = runTest {
        val battery = MutableStateFlow(
            BatteryState(
                percent = BatteryPercent.fromRaw(99, 100),
                isCharging = true,
                isPowerSaveMode = false,
            ),
        )
        batteryEventFlow(battery).test {
            expectNoEvents()
            battery.value = BatteryState(
                percent = BatteryPercent.fromRaw(99, 100),
                isCharging = false,
                isPowerSaveMode = false,
            )
            awaitItem() shouldBe BatteryEvent.ChargingStopped
            expectNoEvents()
        }
    }

    @Test
    fun `emits PowerSaveModeEnabled when power save mode turns on`() = runTest {
        val battery = MutableStateFlow(
            BatteryState(
                percent = BatteryPercent.fromRaw(99, 100),
                isCharging = true,
                isPowerSaveMode = false,
            ),
        )
        batteryEventFlow(battery).test {
            expectNoEvents()
            battery.value = BatteryState(
                percent = BatteryPercent.fromRaw(99, 100),
                isCharging = true,
                isPowerSaveMode = true,
            )
            awaitItem() shouldBe BatteryEvent.PowerSaveModeEnabled
            expectNoEvents()
        }
    }

    @Test
    fun `emits PowerSaveModeDisabled when power save mode turns off`() = runTest {
        val battery = MutableStateFlow(
            BatteryState(
                percent = BatteryPercent.fromRaw(99, 100),
                isCharging = true,
                isPowerSaveMode = true,
            ),
        )
        batteryEventFlow(battery).test {
            expectNoEvents()
            battery.value = BatteryState(
                percent = BatteryPercent.fromRaw(99, 100),
                isCharging = true,
                isPowerSaveMode = false,
            )
            awaitItem() shouldBe BatteryEvent.PowerSaveModeDisabled
            expectNoEvents()
        }
    }

    @Test
    fun `does not emit events when only battery percent changes`() = runTest {
        val battery = MutableStateFlow(
            BatteryState(
                percent = BatteryPercent.fromRaw(99, 100),
                isCharging = true,
                isPowerSaveMode = true,
            ),
        )
        batteryEventFlow(battery).test {
            expectNoEvents()
            battery.value = BatteryState(
                percent = BatteryPercent.fromRaw(98, 100),
                isCharging = true,
                isPowerSaveMode = true,
            )
            expectNoEvents()
        }
    }

    @Test
    fun `emits both events when charging and power save mode change simultaneously`() = runTest {
        val battery = MutableStateFlow(
            BatteryState(
                percent = BatteryPercent.fromRaw(99, 100),
                isCharging = false,
                isPowerSaveMode = true,
            ),
        )
        batteryEventFlow(battery).test {
            expectNoEvents()
            battery.value = BatteryState(
                percent = BatteryPercent.fromRaw(99, 100),
                isCharging = true,
                isPowerSaveMode = false,
            )
            setOf(awaitItem(), awaitItem()) shouldBe setOf(
                BatteryEvent.ChargingStarted,
                BatteryEvent.PowerSaveModeDisabled,
            )
            runCurrent()
            expectNoEvents()
        }
    }

    @Test
    fun `does not emit duplicate charging events when percent changes`() = runTest {
        val battery = MutableStateFlow(
            BatteryState(
                percent = BatteryPercent.fromRaw(50, 100),
                isCharging = false,
                isPowerSaveMode = true,
            ),
        )
        batteryEventFlow(battery).test {
            expectNoEvents()
            battery.value = battery.value.copy(isCharging = true)
            awaitItem() shouldBe BatteryEvent.ChargingStarted
            for (percent in 51..53) {
                battery.value = battery.value.copy(percent = BatteryPercent.fromRaw(percent, 100))
                runCurrent()
                expectNoEvents()
            }
        }
    }
}
