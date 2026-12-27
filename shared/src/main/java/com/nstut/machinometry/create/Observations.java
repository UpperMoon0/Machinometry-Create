package com.nstut.machinometry.create;

import com.nstut.machinometry.api.Reading;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** Server-thread only. Keys are machine instances, never coordinates or network IDs. */
public final class Observations {
    private static final Map<BlockEntity, Map<Integer, EventWindow>> windows = new WeakHashMap<>();

    private Observations() {}

    static Reading rate(BlockEntity machine, int channel) {
        long tick = machine.getLevel().getGameTime();
        Map<Integer, EventWindow> channels = windows.computeIfAbsent(machine, key -> new HashMap<>());
        EventWindow window = channels.get(channel);
        if (window == null || window.expired(tick)) {
            window = new EventWindow(tick);
            channels.put(channel, window);
        }
        BigInteger count = window.read(tick);
        return count == null ? Reading.unavailable() : Reading.of(count);
    }

    public static void event(BlockEntity machine) {
        if (machine.getLevel() instanceof ServerLevel server)
            add(machine, 0, server.getGameTime(), 1);
    }

    public static void cross(BlockEntity controller, float from, float to, int amount) {
        if (!(controller.getLevel() instanceof ServerLevel server) || windows.isEmpty()) return;
        int a = EventWindow.segment(from), b = EventWindow.segment(to);
        for (int i = Math.min(a, b); i < Math.max(a, b); i++)
            add(controller, i, server.getGameTime(), amount);
    }

    private static void add(BlockEntity machine, int channel, long tick, int amount) {
        var channels = windows.get(machine);
        if (channels == null) return;
        EventWindow window = channels.get(channel);
        if (window == null) return;
        if (window.expired(tick)) {
            channels.remove(channel);
            if (channels.isEmpty()) windows.remove(machine);
        } else {
            window.add(tick, amount);
        }
    }
}
