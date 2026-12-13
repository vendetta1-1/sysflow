package com.sysflow.sysflow

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.Looper
import android.os.PowerManager
import app.cash.turbine.test
import com.sysflow.sysflow.battery.BatteryPercent
import com.sysflow.sysflow.battery.BatteryState
import com.sysflow.sysflow.network.NetworkState
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.junit.jupiter.RobolectricExtension

@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(RobolectricExtension::class)
class SysFlowTest {

    private lateinit var context: Context
    private lateinit var application: Application

    @BeforeEach
    fun setup() {
        context = RuntimeEnvironment.getApplication()
        application = context as Application
    }

    private val batteryManager: BatteryManager
        get() = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager

    private val powerManager: PowerManager
        get() = context.getSystemService(Context.POWER_SERVICE) as PowerManager

    @Test
    fun `sysFlow returns the same instance`() {
        context.sysFlow shouldBe context.sysFlow
    }

    @Test
    fun `battery state is seeded on creation`() = runTest {
        shadowOf(batteryManager).setIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY, 42)
        shadowOf(batteryManager).setIsCharging(true)
        shadowOf(powerManager).setIsPowerSaveMode(true)

        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler) + Job())
        try {
            SysFlow(context, scope).battery.value shouldBe BatteryState(
                percent = BatteryPercent.fromRaw(rawLevel = 42, scale = 100),
                isCharging = true,
                isPowerSaveMode = true,
            )
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `collectors share the same receivers`() = runTest {
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler) + Job())
        try {
            val sysFlow = SysFlow(context, scope)

            sysFlow.battery.test {
                awaitItem()

                sysFlow.battery.test {
                    awaitItem()

                    shadowOf(application).registeredReceivers.size shouldBe 2

                    context.sendBroadcast(
                        batteryIntent(
                            level = 42,
                            status = BatteryManager.BATTERY_STATUS_CHARGING,
                        ),
                    )
                    shadowOf(Looper.getMainLooper()).idle()

                    awaitItem().percent.value shouldBe 42
                    cancelAndIgnoreRemainingEvents()
                }

                awaitItem().percent.value shouldBe 42
                cancelAndIgnoreRemainingEvents()
            }

            advanceTimeBy(5_001)
            runCurrent()

            shadowOf(application).registeredReceivers.isEmpty() shouldBe true
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `receivers are unregistered when the last collector leaves`() = runTest {
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler) + Job())
        try {
            val sysFlow = SysFlow(context, scope)

            val first = launch { sysFlow.battery.collect {} }
            advanceUntilIdle()
            shadowOf(application).registeredReceivers.size shouldBe 2

            val second = launch { sysFlow.battery.collect {} }
            advanceUntilIdle()
            shadowOf(application).registeredReceivers.size shouldBe 2

            first.cancelAndJoin()
            advanceUntilIdle()
            shadowOf(application).registeredReceivers.size shouldBe 2

            second.cancelAndJoin()
            advanceTimeBy(5_001)
            runCurrent()

            shadowOf(application).registeredReceivers.isEmpty() shouldBe true
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `network state is exposed`() = runTest {
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler) + Job())
        try {
            SysFlow(context, scope).network.value shouldBe NetworkState(
                isConnected = true,
                hasInternet = false,
            )
        } finally {
            scope.cancel()
        }
    }

    private fun batteryIntent(level: Int, status: Int): Intent =
        Intent(Intent.ACTION_BATTERY_CHANGED).apply {
            putExtra(BatteryManager.EXTRA_LEVEL, level)
            putExtra(BatteryManager.EXTRA_SCALE, 100)
            putExtra(BatteryManager.EXTRA_STATUS, status)
        }
}
