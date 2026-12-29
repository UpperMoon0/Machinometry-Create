package com.nstut.machinometry.create;

import java.math.BigInteger;

/** Last 20 complete server ticks, with a separate slot for this tick.
 * Excluding both the subscription tick and the current tick makes readings
 * independent of whether the probe or the observed machine ticks first. */
final class EventWindow {
    private static final int PERIOD = 20;
    private final long[] stamps = new long[PERIOD + 1];
    private final BigInteger[] counts = new BigInteger[PERIOD + 1];
    private final long start;
    private long refreshed;

    EventWindow(long tick) {
        start = refreshed = tick;
    }

    boolean expired(long tick) {
        return tick < refreshed || tick - refreshed > 40;
    }

    void add(long tick, long amount) {
        if (tick <= start || amount <= 0 || expired(tick)) return;
        int slot = (int) Math.floorMod(tick, (long) counts.length);
        BigInteger previous = stamps[slot] == tick && counts[slot] != null ? counts[slot] : BigInteger.ZERO;
        counts[slot] = previous.add(BigInteger.valueOf(amount));
        stamps[slot] = tick;
    }

    BigInteger read(long tick) {
        refreshed = tick;
        if (tick - start <= PERIOD) return null;
        BigInteger sum = BigInteger.ZERO;
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] != null && stamps[i] >= tick - PERIOD && stamps[i] < tick)
                sum = sum.add(counts[i]);
        }
        return sum;
    }

    static int segment(float position) {
        return (int) Math.floor(position + 0.5);
    }
}
