package com.nstut.machinometry.create;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class PressWindowTest {
    @Test public void cycleFinishesOnResetAndExpires() {
        PressWindow window = new PressWindow();
        for (int i = 0; i < 20; i++) assertEquals(-1, window.sample(i, i == 19 ? 1290 : 0));
        for (int i = 20; i < 40; i++) {
            assertEquals(1, window.sample(i, 0));
            assertEquals(1, window.sample(i, 0));
        }
        assertEquals(0, window.sample(40, 0));
    }

    @Test public void ignoresIncompleteAndInterruptedCycles() {
        PressWindow window = new PressWindow();
        for (int i = 0; i < 20; i++) window.sample(i, 1200);
        assertEquals(0, window.sample(20, 0));
        window.sample(21, 1280);
        assertEquals(-1, window.sample(23, 0));
        for (int i = 24; i < 43; i++) assertEquals(-1, window.sample(i, 0));
        assertEquals(0, window.sample(43, 0));
    }
}
