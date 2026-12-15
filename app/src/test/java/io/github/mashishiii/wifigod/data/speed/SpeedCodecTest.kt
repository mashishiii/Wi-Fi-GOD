package io.github.mashishiii.wifigod.data.speed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedCodecTest {
    private val rec = SpeedRecord(
        id = 1, timeMs = 1_797_345_947_000, place = "リビング", host = "192.168.10.20", durationSec = 10, streams = 4,
        results = listOf(
            DirResult(Direction.DOWN, 612.4, 701.0, 512.3, 3, 1729, listOf(600.0, 701.0)),
            DirResult(Direction.UP, 455.0, 480.0, 420.0, 12, 1921),
        ),
        radio = RadioSnapshot("GOD-NET-6E", "f0:9f:c2:6e:12:34", -52, 6135, 3, 6, 1921, 1729),
    )

    @Test fun historyRoundTrip() {
        val text = SpeedCodec.encodeHistory(listOf(rec))
        assertEquals(listOf(rec), SpeedCodec.decodeHistory(text))
    }

    @Test fun settingsRoundTripAndDefaults() {
        val s = SpeedSettings(host = "nas.local", port = 5202, mode = DirectionMode.DOWN, durationSec = 30, streams = 8, place = "寝室")
        assertEquals(s, SpeedCodec.decodeSettings(SpeedCodec.encodeSettings(s)))
        assertEquals(SpeedSettings(), SpeedCodec.decodeSettings(null))
        assertEquals(5201, SpeedCodec.decodeSettings("{}").port)
    }

    @Test fun brokenTextGivesEmpty() {
        assertTrue(SpeedCodec.decodeHistory("not json").isEmpty())
        assertEquals(SpeedSettings(), SpeedCodec.decodeSettings("[1,2"))
    }

    @Test fun addPutsNewestFirstAndCaps() {
        var list = emptyList<SpeedRecord>()
        for (i in 1..(SpeedCodec.MAX_HISTORY + 5)) list = SpeedCodec.add(list, rec.copy(id = i.toLong()))
        assertEquals(SpeedCodec.MAX_HISTORY, list.size)
        assertEquals((SpeedCodec.MAX_HISTORY + 5).toLong(), list.first().id)
    }
}
