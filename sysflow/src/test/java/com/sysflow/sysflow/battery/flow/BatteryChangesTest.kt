package com.sysflow.sysflow.battery.flow

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.Looper
import app.cash.turbine.test
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.junit.jupiter.RobolectricExtension

@ExtendWith(RobolectricExtension::class)
class BatteryChangesTest {

    private lateinit var context: Context

    @BeforeEach
    fun setup() {
        context = RuntimeEnvironment.getApplication()
    }

    @Test
    fun `emits seed on subscribe`() = runTest {
        context.batteryChanges().test {
            awaitItem().percent.value shouldBe 1
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `emits reading on broadcast`() = runTest {
        context.batteryChanges().test {
            awaitItem()

            context.sendBroadcast(batteryIntent(42, BatteryManager.BATTERY_STATUS_CHARGING))
            shadowOf(Looper.getMainLooper()).idle()

            val reading = awaitItem()
            reading.percent.value shouldBe 42
            reading.isCharging shouldBe true
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `does not emit identical reading twice`() = runTest {
        context.batteryChanges().test {
            awaitItem()

            context.sendBroadcast(batteryIntent(42, BatteryManager.BATTERY_STATUS_DISCHARGING))
            shadowOf(Looper.getMainLooper()).idle()
            awaitItem().percent.value shouldBe 42

            context.sendBroadcast(batteryIntent(42, BatteryManager.BATTERY_STATUS_DISCHARGING))
            shadowOf(Looper.getMainLooper()).idle()

            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `unregisters receiver on cancel`() = runTest {
        val application = context as Application
        val job = launch { context.batteryChanges().collect {} }
        advanceUntilIdle()

        shadowOf(application).registeredReceivers.size shouldBe 1

        job.cancelAndJoin()

        shadowOf(application).registeredReceivers.isEmpty() shouldBe true
    }

    private fun batteryIntent(level: Int, status: Int): Intent =
        Intent(Intent.ACTION_BATTERY_CHANGED).apply {
            putExtra(BatteryManager.EXTRA_LEVEL, level)
            putExtra(BatteryManager.EXTRA_SCALE, 100)
            putExtra(BatteryManager.EXTRA_STATUS, status)
        }
}
