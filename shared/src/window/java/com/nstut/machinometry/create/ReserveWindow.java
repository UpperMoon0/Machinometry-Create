package com.nstut.machinometry.create;

import com.nstut.machinometry.api.Reading;
import java.util.Map;
import java.util.WeakHashMap;

/** Lowest free SU during 200 consecutive observed server ticks, shared by network identity. */
final class ReserveWindow {
    private static final int LENGTH = 200;
    // Server thread only. Values never retain a network, tile or level.
    private static final Map<Object, ReserveWindow> windows = new WeakHashMap<>();

    private final long[] ticks = new long[LENGTH];
    private final float[] free = new float[LENGTH];
    private final float[] capacities = new float[LENGTH];
    private int head, size, observed;
    private long lastTick;
    private Reading reading = Reading.unavailable();
    private float reportedFree, reportedCapacity;

    static Reading observe(Object network, long tick, float demand, float capacity) {
        return windows.computeIfAbsent(network, ignored -> new ReserveWindow()).sample(tick, demand, capacity);
    }

    private Reading sample(long tick, float demand, float capacity) {
        if (observed > 0 && tick == lastTick) return reading;
        if (!Float.isFinite(capacity) || !Float.isFinite(demand) || capacity < 0 || demand < 0) {
            observed = 0;
            return reading = Reading.unavailable();
        }
        if (observed == 0 || tick != lastTick + 1) {
            head = size = observed = 0;
            reading = Reading.unavailable();
        }
        lastTick = tick;

        // Monotonic deque. On ties prefer the newest sample and its own capacity.
        if (size > 0 && tick - ticks[head] >= LENGTH) {
            head = (head + 1) % LENGTH;
            size--;
        }
        float available = Math.max(0, capacity - demand);
        while (size > 0 && free[(head + size - 1) % LENGTH] >= available) size--;
        int tail = (head + size) % LENGTH;
        ticks[tail] = tick;
        free[tail] = available;
        capacities[tail] = capacity;
        size++;
        if (observed < LENGTH) observed++;
        if (observed < LENGTH) return reading;
        if (!reading.available() || reportedFree != free[head] || reportedCapacity != capacities[head]) {
            reportedFree = free[head];
            reportedCapacity = capacities[head];
            reading = Reading.of(reportedFree, reportedCapacity);
        }
        return reading;
    }
}
