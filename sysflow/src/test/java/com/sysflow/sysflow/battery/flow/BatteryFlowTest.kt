package com.sysflow.sysflow.battery.flow

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.Looper
import android.os.PowerManager
import app.cash.turbine.test
import com.sysflow.sysflow.battery.BatteryState
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.junit.jupiter.RobolectricExtension

@OptIn(ExperimentalCoroutinesApi::class)
@ExtendWith(RobolectricExtension::class)
class BatteryFlowTest {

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
    fun `isCharging is true when device is charging`() = runTest {
        shadowOf(batteryManager).setIsCharging(true)

        withBatteryFlow { flow ->
            flow.test {
                awaitItem().isCharging shouldBe true
                cancelAndIgnoreRemainingEvents()
            }
        }
    }

    @Test
    fun `isPowerSaveMode is true when power save mode is enabled`() = runTest {
        shadowOf(powerManager).setIsPowerSaveMode(true)

        withBatteryFlow { flow ->
            flow.test {
                awaitItem().isPowerSaveMode shouldBe true
                cancelAndIgnoreRemainingEvents()
            }
        }
    }

    @Test
    fun `state reflects percent from battery manager`() = runTest {
        shadowOf(batteryManager).setIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY, 42)

        withBatteryFlow { flow ->
            flow.test {
                awaitItem().percent.value shouldBe 42
                cancelAndIgnoreRemainingEvents()
            }
        }
    }

    @Test
    fun `updates state on battery broadcast`() = runTest {
        withBatteryFlow { flow ->
            flow.test {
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
    }

    @Test
    fun `updates isPowerSaveMode on power save mode broadcast`() = runTest {
        withBatteryFlow { flow ->
            flow.test {
                awaitItem().isPowerSaveMode shouldBe false

                shadowOf(powerManager).setIsPowerSaveMode(true)
                context.sendBroadcast(Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
                shadowOf(Looper.getMainLooper()).idle()

                awaitItem().isPowerSaveMode shouldBe true
                cancelAndIgnoreRemainingEvents()
            }
        }
    }

    @Test
    fun `does not emit identical state`() = runTest {
        withBatteryFlow { flow ->
            flow.test {
                awaitItem()

                context.sendBroadcast(
                    batteryIntent(
                        level = 0,
                        status = BatteryManager.BATTERY_STATUS_DISCHARGING,
                    ),
                )
                shadowOf(Looper.getMainLooper()).idle()

                expectNoEvents()
                cancelAndIgnoreRemainingEvents()
            }
        }
    }

    @Test
    fun `registers both receivers while collected`() = runTest {
        withBatteryFlow { flow ->
            flow.test {
                awaitItem()

                shadowOf(application).registeredReceivers.size shouldBe 2
                cancelAndIgnoreRemainingEvents()
            }
        }

        shadowOf(application).registeredReceivers.isEmpty() shouldBe true
    }

    private suspend fun TestScope.withBatteryFlow(block: suspend (Flow<BatteryState>) -> Unit) {
        val scope = CoroutineScope(UnconfinedTestDispatcher(testScheduler) + Job())
        try {
            block(context.batteryFlow(scope).state)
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
