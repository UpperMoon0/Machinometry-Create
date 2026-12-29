package com.nstut.machinometry.create;

/** One spinning/stopped observation per game tick over a full ten-second window. */
final class DutyCycle {
    private final boolean[] moving = new boolean[200];
    private long lastTick = Long.MIN_VALUE;
    private int filled;
    private int active;
    private int index;

    int sample(long tick, boolean spinning) {
        if (tick != lastTick) {
            if (lastTick + 1 != tick) {
                index = filled = active = 0;
            }
            if (filled == moving.length) {
                if (moving[index]) active--;
            } else {
                filled++;
            }
            moving[index] = spinning;
            if (spinning) active++;
            index = (index + 1) % moving.length;
            lastTick = tick;
        }
        return filled == moving.length ? active : -1;
    }
}
