package app.anclass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimerStateTest {
    @Test fun countsDownPausesAndResumes() {
        val t = TimerState().started(10_000, now = 1_000)
        assertEquals(7_000, t.remaining(4_000))
        val p = t.paused(4_000)
        assertEquals(7_000, p.remaining(99_000))
        assertEquals(5_000, p.resumed(100_000).remaining(102_000))
    }

    @Test fun ringsOnlyOnceTimeIsUp() {
        val t = TimerState().started(10_000, 0)
        assertEquals(Phase.Running, t.expired(9_999).phase)
        assertEquals(Phase.Ringing, t.expired(10_000).phase)
        assertEquals(Phase.Paused, t.paused(5_000).expired(20_000).phase)
    }

    @Test fun addingAMinute() {
        val t = TimerState().started(30_000, 0).plus(60_000, 10_000)
        assertEquals(80_000, t.remaining(10_000))
        assertEquals(80_000, t.totalMs)
        val snoozed = TimerState().started(1_000, 0).expired(1_000).plus(60_000, 5_000)
        assertEquals(Phase.Running, snoozed.phase)
        assertEquals(60_000, snoozed.remaining(5_000))
    }

    @Test fun keypadEntry() {
        val e = listOf(9, 0).fold(Entry(0)) { a, d -> a.push(d) }
        assertEquals(90, e.seconds)
        assertEquals(Entry.of(0, 1, 30), e.normalized())
        assertEquals(Entry(9), e.pop())
        assertEquals(Entry(123456), Entry(123456).push(7))
        assertEquals(Entry.of(23, 59, 59), Entry(999999).normalized())
    }

    @Test fun clockTextRoundsUp() {
        assertEquals("5:00", clockText(300_000))
        assertEquals("5:00", clockText(299_001))
        assertEquals("0:00", clockText(0))
        assertEquals("1:00:05", clockText(3_605_000, true))
    }

    @Test fun eraLineup() {
        assertEquals(listOf(1, 2, 4, 5, 6, 7, 8, 9, 10, 11, 12, 14, 15, 16, 17), Era.of(Platform.Android).map { it.version })
        assertEquals((1..18).toList(), Era.of(Platform.Ios).map { it.version })
        assertNull(Era.A17.step(1))
        assertNull(Era.I1.step(-1))
        assertEquals(Era.A5, Era.I8.counterpart(Platform.Android))
    }
}
