package com.nstut.machinometry.create;

import java.util.Arrays;

/** Create Legacy clears progress on the tick after reaching 1280. */
final class PressWindow {
    private final boolean[] strokes = new boolean[20];
    private int index, samples, previous, total;
    private long last = Long.MIN_VALUE;

    int sample(long tick, int progress) {
        if (last != tick) {
            if (tick != last + 1) {
                Arrays.fill(strokes, false);
                index = samples = total = 0;
            } else {
                if (strokes[index]) total--;
                strokes[index] = previous >= 1280 && progress == 0;
                if (strokes[index]) total++;
                index = (index + 1) % strokes.length;
                if (samples < strokes.length) samples++;
            }
            previous = progress;
            last = tick;
        }
        return samples == strokes.length ? total : -1;
    }
}
