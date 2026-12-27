package com.nstut.machinometry.create;

import org.junit.Test;

import static org.junit.Assert.*;

public class BeltWindowTest {
    @Test public void measuresCrossingsOnceAndExpiresAfterTwentyTicks() {
        BeltWindow window = new BeltWindow();
        for (int t = 0; t < 20; t++) {
            assertTrue(window.begin(t, true));
            assertEquals(-1, window.rate());
        }
        assertTrue(window.begin(20, true));
        window.observe(-.125, 0, 7);
        window.observe(.125, -.01, 11);
        window.observe(.05, .1, 13);
        window.observe(0, 0, 17);
        assertFalse(window.begin(20, true));
        assertEquals(18, window.rate());
        window.begin(21, true);
        window.observe(0, .125, 7);
        for (int t = 22; t <= 39; t++) window.begin(t, true);
        assertEquals(18, window.rate());
        window.begin(40, true);
        assertEquals(0, window.rate());
    }

    @Test public void gapsOrRotationInvalidateTheInterval() {
        BeltWindow window = new BeltWindow();
        for (int t = 0; t <= 20; t++) window.begin(t, false);
        window.observe(.1, 0, 4);
        assertEquals(4, window.rate());
        window.begin(21, true);
        assertEquals(-1, window.rate());
        for (int t = 22; t <= 41; t++) window.begin(t, true);
        assertEquals(0, window.rate());
        window.begin(43, true);
        assertEquals(-1, window.rate());
    }
}
