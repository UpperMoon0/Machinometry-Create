package com.nstut.machinometry.create;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class MillstoneWindowTest {
    @Test public void countsOnlyFullyObservedTicksAndResetsAcrossGaps() {
        MillstoneWindow window = new MillstoneWindow();
        for (int tick = 0; tick <= 20; tick++) {
            assertEquals(-1, window.sample(tick));
            if (tick == 0 || tick == 20) window.completed(tick);
        }
        window.completed(21);
        assertEquals(1, window.sample(21));
        assertEquals(1, window.sample(21));
        for (int tick = 22; tick <= 40; tick++) assertEquals(2, window.sample(tick));
        assertEquals(1, window.sample(41));
        assertEquals(0, window.sample(42));
        window.completed(43);
        assertEquals(-1, window.sample(44));
        for (int tick = 45; tick <= 64; tick++) assertEquals(-1, window.sample(tick));
        assertEquals(0, window.sample(65));
    }
}
