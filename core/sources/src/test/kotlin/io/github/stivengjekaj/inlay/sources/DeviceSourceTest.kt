package io.github.stivengjekaj.inlay.sources

import io.github.stivengjekaj.inlay.expr.Value
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeviceSourceTest {
    private fun source(
        storage: Pair<Long, Long>? = 12_340_000_000L to 64_000_000_000L,
        memory: Pair<Long, Long>? = 1_500_000_000L to 4_000_000_000L,
        network: String = "wifi",
        ringer: Int = DeviceSource.RINGER_NORMAL
    ) = DeviceSource({ storage }, { memory }, { network }, { ringer }, "Pixel Test")

    @Test
    fun bytesBecomeGigabytes() {
        val v = source().values()
        assertEquals(Value.Num(12.3), v["device.storageFree"])
        assertEquals(Value.Num(64.0), v["device.storageTotal"])
        assertEquals(Value.Num(1.5), v["device.memoryFree"])
        assertEquals(Value.Num(4.0), v["device.memoryTotal"])
        assertEquals(Value.Str("Pixel Test"), v["device.model"])
    }

    @Test
    fun ringerNames() {
        assertEquals(Value.Str("normal"), source(ringer = DeviceSource.RINGER_NORMAL).values()["device.ringer"])
        assertEquals(Value.Str("vibrate"), source(ringer = DeviceSource.RINGER_VIBRATE).values()["device.ringer"])
        assertEquals(Value.Str("silent"), source(ringer = DeviceSource.RINGER_SILENT).values()["device.ringer"])
        assertEquals(Value.Str("normal"), source(ringer = 99).values()["device.ringer"])
    }

    @Test
    fun noNetworkIsNone() {
        assertEquals(Value.Str("none"), source(network = "none").values()["device.network"])
        assertEquals(Value.Str("cellular"), source(network = "cellular").values()["device.network"])
    }

    @Test
    fun missingReadersGiveNoValue() {
        val v = source(storage = null, memory = null).values()
        assertNull(v["device.storageFree"])
        assertNull(v["device.memoryTotal"])
        assertEquals(Value.Str("wifi"), v["device.network"])
    }
}
