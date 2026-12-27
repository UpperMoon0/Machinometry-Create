package com.nstut.machinometry.create;

import java.util.Arrays;

/** Track actual entity movement, never inventory changes or intended belt speed. */
final class BeltWindow {
    private final long[] buckets = new long[20];
    private long last = Long.MIN_VALUE, total;
    private int samples, index;
    private boolean alongX;

    boolean begin(long tick, boolean axisX) {
        if (last == tick && alongX == axisX) return false;
        if (tick != last + 1 || alongX != axisX) {
            Arrays.fill(buckets, 0);
            index = samples = 0;
            total = 0;
        } else {
            index = (index + 1) % buckets.length;
            total -= buckets[index];
            buckets[index] = 0;
            if (samples < buckets.length) samples++;
        }
        last = tick;
        alongX = axisX;
        return true;
    }

    void observe(double before, double after, int count) {
        if (samples == 0 || count <= 0) return;
        if ((before < 0 && after >= 0) || (before > 0 && after <= 0)) {
            buckets[index] += count;
            total += count;
        }
    }

    long rate() {
        return samples == buckets.length ? total : -1;
    }
}
