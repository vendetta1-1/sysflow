package com.sysflow.sysflow

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Looper
import android.os.PowerManager
import app.cash.turbine.test
import com.sysflow.sysflow.battery.BatteryPercent
import com.sysflow.sysflow.battery.BatteryState
import com.sysflow.sysflow.battery.event.BatteryEvent
import com.sysflow.sysflow.network.NetworkState
import com.sysflow.sysflow.network.event.NetworkEvent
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
import org.robolectric.shadows.ShadowNetworkCapabilities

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

    @Test
    fun `events emits ChargingStarted on battery broadcast`() = runTest {
        shadowOf(batteryManager).setIsCharging(false)
        val sysFlow = SysFlow(context, backgroundScope)
        sysFlow.events.test {
            runCurrent()
            expectNoEvents()
            context.sendBroadcast(batteryIntent(42, BatteryManager.BATTERY_STATUS_CHARGING))
            shadowOf(Looper.getMainLooper()).idle()
            awaitItem() shouldBe BatteryEvent.ChargingStarted
            sysFlow.battery.value.isCharging shouldBe true
        }
    }

    @Test
    fun `battery and events share the same receivers`() = runTest {
        val sysFlow = SysFlow(context, backgroundScope)
        val collector = backgroundScope.launch { sysFlow.battery.collect {} }
        runCurrent()
        val receivers = shadowOf(application).registeredReceivers.toList()
        receivers.size shouldBe 2
        sysFlow.events.test {
            runCurrent()
            shadowOf(application).registeredReceivers.toList() shouldBe receivers
        }
        collector.cancelAndJoin()
    }

    @Test
    fun `releases receivers after last event subscriber leaves`() = runTest {
        val sysFlow = SysFlow(context, backgroundScope)
        sysFlow.events.test {
            runCurrent()
            shadowOf(application).registeredReceivers.size shouldBe 2
        }
        // Both events and battery keep their upstream alive for five seconds.
        advanceTimeBy(9_999)
        runCurrent()
        shadowOf(application).registeredReceivers.size shouldBe 2
        advanceTimeBy(1)
        runCurrent()
        shadowOf(application).registeredReceivers.isEmpty() shouldBe true
    }

    @Test
    fun `does not emit stale charging events after observation restarts`() = runTest {
        shadowOf(batteryManager).setIsCharging(false)
        val sysFlow = SysFlow(context, backgroundScope)
        sysFlow.events.test {
            runCurrent()
            sysFlow.battery.value.isCharging shouldBe false
            expectNoEvents()
        }
        advanceTimeBy(10_000)
        runCurrent()
        shadowOf(application).registeredReceivers.isEmpty() shouldBe true
        shadowOf(batteryManager).setIsCharging(true)

        sysFlow.events.test {
            runCurrent()
            sysFlow.battery.value.isCharging shouldBe true
            expectNoEvents()
            context.sendBroadcast(batteryIntent(42, BatteryManager.BATTERY_STATUS_DISCHARGING))
            shadowOf(Looper.getMainLooper()).idle()
            awaitItem() shouldBe BatteryEvent.ChargingStopped
        }
    }

    @Test
    fun `does not emit stale network events after observation restarts`() = runTest {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val network = checkNotNull(manager.activeNetwork)
        val capabilities = ShadowNetworkCapabilities.newInstance()
        shadowOf(capabilities).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        shadowOf(capabilities).addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        shadowOf(manager).setNetworkCapabilities(network, capabilities)
        val sysFlow = SysFlow(context, backgroundScope)
        sysFlow.events.test {
            runCurrent()
            sysFlow.network.value.isOnline shouldBe true
            expectNoEvents()
        }
        advanceTimeBy(10_000)
        runCurrent()
        shadowOf(manager).networkCallbacks.isEmpty() shouldBe true
        shadowOf(manager).setNetworkCapabilities(network, ShadowNetworkCapabilities.newInstance())
        shadowOf(Looper.getMainLooper()).idle()

        sysFlow.events.test {
            runCurrent()
            sysFlow.network.value.isOnline shouldBe false
            expectNoEvents()
            shadowOf(manager).setNetworkCapabilities(network, capabilities)
            shadowOf(Looper.getMainLooper()).idle()
            awaitItem() shouldBe NetworkEvent.NetworkRestored
        }
    }

    private fun batteryIntent(level: Int, status: Int): Intent =
        Intent(Intent.ACTION_BATTERY_CHANGED).apply {
            putExtra(BatteryManager.EXTRA_LEVEL, level)
            putExtra(BatteryManager.EXTRA_SCALE, 100)
            putExtra(BatteryManager.EXTRA_STATUS, status)
        }
}
