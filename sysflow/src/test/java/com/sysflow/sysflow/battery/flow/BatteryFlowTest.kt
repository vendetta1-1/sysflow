package com.sysflow.sysflow.battery.flow

import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.Looper
import android.os.PowerManager
import app.cash.turbine.test
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.junit.jupiter.RobolectricExtension

@ExtendWith(RobolectricExtension::class)
class BatteryFlowTest {

    private lateinit var context: Context

    @BeforeEach
    fun setup() {
        context = RuntimeEnvironment.getApplication()
    }

    private val batteryManager: BatteryManager
        get() = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager

    private val powerManager: PowerManager
        get() = context.getSystemService(Context.POWER_SERVICE) as PowerManager

    @Test
    fun `isCharging is true when device is charging`() = runTest {
        shadowOf(batteryManager).setIsCharging(true)

        context.batteryFlow().test {
            awaitItem().isCharging shouldBe true
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `isEconomy is true when power save mode is enabled`() = runTest {
        shadowOf(powerManager).setIsPowerSaveMode(true)

        context.batteryFlow().test {
            awaitItem().isEconomy shouldBe true
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `state reflects percent from battery manager`() = runTest {
        shadowOf(batteryManager).setIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY, 42)

        context.batteryFlow().test {
            awaitItem().percent.value shouldBe 42
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `updates state on battery broadcast`() = runTest {
        context.batteryFlow().test {
            awaitItem()

            context.sendBroadcast(
                batteryIntent(
                    level = 42,
                    status = BatteryManager.BATTERY_STATUS_CHARGING,
                ),
            )
            shadowOf(Looper.getMainLooper()).idle()

            val updated = awaitItem()
            updated.percent.value shouldBe 42
            updated.isCharging shouldBe true
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `updates isEconomy on power save mode broadcast`() = runTest {
        context.batteryFlow().test {
            awaitItem().isEconomy shouldBe false

            shadowOf(powerManager).setIsPowerSaveMode(true)
            context.sendBroadcast(Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
            shadowOf(Looper.getMainLooper()).idle()

            awaitItem().isEconomy shouldBe true
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun batteryIntent(level: Int, status: Int): Intent =
        Intent(Intent.ACTION_BATTERY_CHANGED).apply {
            putExtra(BatteryManager.EXTRA_LEVEL, level)
            putExtra(BatteryManager.EXTRA_SCALE, 100)
            putExtra(BatteryManager.EXTRA_STATUS, status)
        }
}
