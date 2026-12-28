package com.nstut.machinometry.create;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class ReserveWindowTest {
    @Test void remembersTheMinimumAndItsCapacityUntilItExpires() {
        Object network = new Object();
        for (int tick = 1; tick < 200; tick++) {
            assertFalse(ReserveWindow.observe(network, tick, tick == 2 ? 96 : 0, 100).available());
            assertFalse(ReserveWindow.observe(network, tick, 100, 100).available());
        }
        var minimum = ReserveWindow.observe(network, 200, 30, 80);
        assertEquals(4, minimum.value().intValueExact());
        assertEquals(100, minimum.capacity().intValueExact());
        assertSame(minimum, ReserveWindow.observe(network, 201, 20, 80));
        var next = ReserveWindow.observe(network, 202, 40, 90);
        assertEquals(50, next.value().intValueExact());
        assertEquals(90, next.capacity().intValueExact());
    }

    @Test void separateNetworksGapsAndInvalidSamplesWarmUpAgain() {
        Object network = new Object();
        for (int tick = 0; tick < 199; tick++) ReserveWindow.observe(network, tick, 0, 40);
        assertFalse(ReserveWindow.observe(new Object(), 199, 12, 40).available());
        assertEquals(0, ReserveWindow.observe(network, 199, 42, 40).value().signum());
        assertFalse(ReserveWindow.observe(network, 201, 2, 40).available());
        for (int tick = 202; tick < 400; tick++) assertFalse(ReserveWindow.observe(network, tick, 2, 40).available());
        assertTrue(ReserveWindow.observe(network, 400, 2, 40).available());
        assertFalse(ReserveWindow.observe(network, 401, Float.NaN, 40).available());
        assertFalse(ReserveWindow.observe(network, 402, 2, 40).available());
        assertFalse(ReserveWindow.observe(network, 1, 0, 40).available());
    }

    @Test void boundedDequeHandlesFullCapacityAndWraparound() {
        Object network = new Object();
        for (int tick = 0; tick < 1000; tick++) {
            var sample = ReserveWindow.observe(network, tick, 0, tick + 0.5f);
            if (tick >= 199) assertEquals(tick - 199 + 0.5f, sample.value().floatValue());
        }
    }
}
