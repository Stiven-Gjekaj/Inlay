// SPDX-License-Identifier: GPL-3.0-or-later
package io.github.stivengjekaj.inlay.sample.moon

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt

const val SYNODIC_DAYS = 29.530588853
const val DAY_MILLIS = 86_400_000.0

/** 2000-01-06 18:14 UTC: a known new moon. */
private const val NEW_MOON_MILLIS = 947_182_440_000L

private val NAMES = listOf(
    "New moon",
    "Waxing crescent",
    "First quarter",
    "Waxing gibbous",
    "Full moon",
    "Waning gibbous",
    "Last quarter",
    "Waning crescent"
)

data class MoonState(val phase: String, val illumination: Double, val ageDays: Double)

/** The moon at [millis], from the mean length of a lunar month. It is correct to about one day. */
fun moonAt(millis: Long): MoonState {
    val days = (millis - NEW_MOON_MILLIS) / DAY_MILLIS
    val age = ((days % SYNODIC_DAYS) + SYNODIC_DAYS) % SYNODIC_DAYS
    val part = age / SYNODIC_DAYS
    val illumination = (1 - cos(2 * PI * part)) / 2
    val name = NAMES[(part * 8).roundToInt() % 8]
    return MoonState(name, illumination, age)
}
