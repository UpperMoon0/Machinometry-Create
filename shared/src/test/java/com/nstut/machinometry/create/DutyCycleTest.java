package com.nstut.machinometry.create;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

final class DutyCycleTest {
    @Test void multipleObserversDoNotDoubleCount() {
        var cycle = new DutyCycle();
        for (int tick = 0; tick < 199; tick++) {
            assertEquals(-1, cycle.sample(tick, tick % 2 == 0));
            assertEquals(-1, cycle.sample(tick, true));
        }
        assertEquals(100, cycle.sample(199, false));
        assertEquals(99, cycle.sample(200, false));
        assertEquals(100, cycle.sample(201, true));
    }

    @Test void discontinuitiesRequireNewWindow() {
        var cycle = new DutyCycle();
        for (int tick = 0; tick < 199; tick++) cycle.sample(tick, true);
        assertEquals(200, cycle.sample(199, true));
        assertEquals(-1, cycle.sample(201, false));
        for (int tick = 202; tick < 400; tick++) cycle.sample(tick, false);
        assertEquals(0, cycle.sample(400, false));
        assertEquals(-1, cycle.sample(1, false));
    }
}
