package com.nstut.machinometry.create;

import java.util.Arrays;

/** Legacy mills complete at most one recipe per tick. Exclude the current tick
 * so the reading is independent of tile tick order. */
final class MillstoneWindow {
    private final long[] events = new long[21];
    private long start, last = Long.MIN_VALUE;

    void completed(long tick) {
        if (tick > start) events[(int) Math.floorMod(tick, 21L)] = tick;
    }

    int sample(long tick) {
        if (last != tick && last + 1 != tick) {
            Arrays.fill(events, Long.MIN_VALUE);
            start = tick;
        }
        last = tick;
        if (tick - start <= 20) return -1;
        int count = 0;
        for (long event : events) if (event >= tick - 20 && event < tick) count++;
        return count;
    }
}
