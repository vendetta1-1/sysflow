package com.sysflow.sysflow.battery.receiver

import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.junit.jupiter.RobolectricExtension

@ExtendWith(RobolectricExtension::class)
class BatteryReceiverTest {

    private lateinit var context: Context

    @BeforeEach
    fun setup() {
        context = RuntimeEnvironment.getApplication()
    }

    @Test
    fun `parses level and scale from intent`() {
        var reading: BatteryReading? = null
        val receiver = BatteryReceiver(onReading = { reading = it })

        receiver.onReceive(
            context,
            batteryIntent(level = 42, scale = 100, status = BatteryManager.BATTERY_STATUS_DISCHARGING),
        )

        reading!!.percent.value shouldBe 42
    }

    @Test
    fun `parses non-standard scale`() {
        var reading: BatteryReading? = null
        val receiver = BatteryReceiver(onReading = { reading = it })

        receiver.onReceive(context, batteryIntent(level = 200, scale = 255, status = 0))

        reading!!.percent.value shouldBe 78
    }

    @Test
    fun `isCharging is true when status is CHARGING`() {
        var reading: BatteryReading? = null
        val receiver = BatteryReceiver(onReading = { reading = it })

        receiver.onReceive(
            context,
            batteryIntent(level = 50, scale = 100, status = BatteryManager.BATTERY_STATUS_CHARGING),
        )

        reading!!.isCharging shouldBe true
    }

    @Test
    fun `isCharging is true when status is FULL`() {
        var reading: BatteryReading? = null
        val receiver = BatteryReceiver(onReading = { reading = it })

        receiver.onReceive(
            context,
            batteryIntent(level = 100, scale = 100, status = BatteryManager.BATTERY_STATUS_FULL),
        )

        reading!!.isCharging shouldBe true
    }

    @Test
    fun `isCharging is false when status is DISCHARGING`() {
        var reading: BatteryReading? = null
        val receiver = BatteryReceiver(onReading = { reading = it })

        receiver.onReceive(
            context,
            batteryIntent(level = 50, scale = 100, status = BatteryManager.BATTERY_STATUS_DISCHARGING),
        )

        reading!!.isCharging shouldBe false
    }

    @Test
    fun `ignores non-battery intents`() {
        var called = false
        val receiver = BatteryReceiver(onReading = { called = true })

        receiver.onReceive(context, Intent(Intent.ACTION_AIRPLANE_MODE_CHANGED))

        called shouldBe false
    }

    private fun batteryIntent(level: Int, scale: Int, status: Int): Intent =
        Intent(Intent.ACTION_BATTERY_CHANGED).apply {
            putExtra(BatteryManager.EXTRA_LEVEL, level)
            putExtra(BatteryManager.EXTRA_SCALE, scale)
            putExtra(BatteryManager.EXTRA_STATUS, status)
        }
}
