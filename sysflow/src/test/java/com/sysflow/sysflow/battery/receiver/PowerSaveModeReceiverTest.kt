package com.sysflow.sysflow.battery.receiver

import android.content.Context
import android.content.Intent
import android.os.PowerManager
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.junit.jupiter.RobolectricExtension

@ExtendWith(RobolectricExtension::class)
class PowerSaveModeReceiverTest {

    private lateinit var context: Context

    @BeforeEach
    fun setup() {
        context = RuntimeEnvironment.getApplication()
    }

    @Test
    fun `reports power save mode enabled`() {
        var reported: Boolean? = null
        val receiver = PowerSaveModeReceiver(
            onChanged = { reported = it },
            isPowerSaveMode = { true },
        )

        receiver.onReceive(context, powerSaveModeIntent())

        reported shouldBe true
    }

    @Test
    fun `reports power save mode disabled`() {
        var reported: Boolean? = null
        val receiver = PowerSaveModeReceiver(
            onChanged = { reported = it },
            isPowerSaveMode = { false },
        )

        receiver.onReceive(context, powerSaveModeIntent())

        reported shouldBe false
    }

    @Test
    fun `ignores unrelated intents`() {
        var reported: Boolean? = null
        val receiver = PowerSaveModeReceiver(
            onChanged = { reported = it },
            isPowerSaveMode = { true },
        )

        receiver.onReceive(context, Intent(Intent.ACTION_BATTERY_CHANGED))

        reported shouldBe null
    }

    private fun powerSaveModeIntent(): Intent =
        Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
}
