package com.sysflow.sysflow.battery

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class BatteryPercentTest {

    @Test
    fun `standard scale maps level to percent`() {
        BatteryPercent.fromRaw(rawLevel = 42, scale = 100).value shouldBe 42
    }

    @Test
    fun `non standard scale is converted to percent`() {
        BatteryPercent.fromRaw(rawLevel = 200, scale = 255).value shouldBe 78
    }

    @Test
    fun `value is clamped to allowed range`() {
        BatteryPercent.fromRaw(rawLevel = 0, scale = 100).value shouldBe 1
        BatteryPercent.fromRaw(rawLevel = 150, scale = 100).value shouldBe 100
    }

    @Test
    fun `unknown scale returns minimum percent`() {
        BatteryPercent.fromRaw(rawLevel = 50, scale = 0).value shouldBe 1
        BatteryPercent.fromRaw(rawLevel = 50, scale = -1).value shouldBe 1
    }
}
