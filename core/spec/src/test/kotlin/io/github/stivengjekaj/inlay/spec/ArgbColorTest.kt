package io.github.stivengjekaj.inlay.spec

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class ArgbColorTest {
    @Test
    fun parsesArgb() = assertEquals(0xFF3A5BA0.toInt(), ArgbColor.parse("#FF3A5BA0").argb)

    @Test
    fun sixDigitsIsOpaque() = assertEquals(0xFF3A5BA0.toInt(), ArgbColor.parse("#3A5BA0").argb)

    @Test
    fun keepsAlpha() = assertEquals(0x803A5BA0.toInt(), ArgbColor.parse("#803a5ba0").argb)

    @Test
    fun rejectsBadColor() {
        assertThrows<SpecException> { ArgbColor.parse("#XYZ") }
        assertThrows<SpecException> { ArgbColor.parse("3A5BA0") }
        assertThrows<SpecException> { ArgbColor.parse("#12345") }
    }

    @Test
    fun formatsAsEightDigits() = assertEquals("#FF3A5BA0", ArgbColor(0xFF3A5BA0.toInt()).toString())
}
