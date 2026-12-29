package com.nstut.machinometry.create;

import java.math.BigInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class EventWindowTest {
    @Test void excludesPartialAndCurrentTicks() {
        var bucket = new EventWindow(3);
        bucket.add(3, 60);
        bucket.add(4, 10);
        bucket.add(23, 8);
        assertNull(bucket.read(23));
        bucket.add(24, 9);
        assertEquals(BigInteger.valueOf(18), bucket.read(24));
        assertEquals(BigInteger.valueOf(17), bucket.read(25));
        assertEquals(BigInteger.ZERO, bucket.read(45));
    }

    @Test void completeTicksCanBeReadByManyMetersWithoutDraining() {
        var bucket = new EventWindow(0);
        for (int tick = 1; tick <= 100; tick++) {
            bucket.add(tick, Long.MAX_VALUE);
            bucket.add(tick, Long.MAX_VALUE);
            bucket.add(tick, -1);
            bucket.add(tick, 0);
            var count = bucket.read(tick);
            if (tick > 20) assertEquals(BigInteger.valueOf(Long.MAX_VALUE).multiply(BigInteger.valueOf(40L)), count);
            assertEquals(count, bucket.read(tick));
        }
    }

    @Test void leasesAreBoundedAndRejectTimeReversal() {
        var bucket = new EventWindow(100);
        assertFalse(bucket.expired(140));
        assertTrue(bucket.expired(141));
        assertTrue(bucket.expired(99));
    }

    @Test void crossingsRespectHalfOpenIntervalsAndHoldOffsets() {
        assertEquals(2, EventWindow.segment(2.5f - 1f / 512));
        assertEquals(3, EventWindow.segment(2.5f + 1f / 512));
        assertEquals(3, EventWindow.segment(2.5f));
        assertEquals(3, EventWindow.segment(2.8f));
        assertEquals(0, EventWindow.segment(0));
        assertEquals(0, EventWindow.segment(-.25f));
        assertEquals(3, EventWindow.segment(3.4f) - EventWindow.segment(.2f));
    }
}
