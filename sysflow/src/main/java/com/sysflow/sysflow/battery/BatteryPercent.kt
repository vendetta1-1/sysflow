package com.sysflow.sysflow.battery

import kotlin.math.roundToInt

@JvmInline
value class BatteryPercent private constructor(val value: Int) {

    init {
        require(value in MIN_PERCENT..MAX_PERCENT) {
            "BatteryPercent must be $MIN_PERCENT..$MAX_PERCENT, got $value"
        }
    }

    companion object {
        private const val MIN_PERCENT = 1
        private const val MAX_PERCENT = 100

        fun fromRaw(rawLevel: Int, scale: Int): BatteryPercent {
            if (scale <= 0) return BatteryPercent(MIN_PERCENT)

            val percent = (rawLevel.toFloat() * MAX_PERCENT / scale).roundToInt()
            return BatteryPercent(percent.coerceIn(MIN_PERCENT, MAX_PERCENT))
        }
    }
}
