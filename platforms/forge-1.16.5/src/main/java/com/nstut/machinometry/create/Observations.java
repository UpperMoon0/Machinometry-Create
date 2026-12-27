package com.nstut.machinometry.create;

import com.nstut.machinometry.api.Reading;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.tileentity.TileEntity;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** Server-thread only. Keys are machine instances, never coordinates or network IDs. */
public final class Observations {
    private static final Map<TileEntity, Map<Integer, EventWindow>> windows = new WeakHashMap<>();

    private Observations() {}

    static Reading rate(TileEntity machine, int channel) {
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

    public static void event(TileEntity machine) {
        if (machine.getLevel() instanceof ServerWorld)
            add(machine, 0, machine.getLevel().getGameTime(), 1);
    }

    public static void cross(TileEntity controller, float from, float to, int amount) {
        if (!(controller.getLevel() instanceof ServerWorld) || windows.isEmpty()) return;
        int a = EventWindow.segment(from), b = EventWindow.segment(to);
        for (int i = Math.min(a, b); i < Math.max(a, b); i++)
            add(controller, i, controller.getLevel().getGameTime(), amount);
    }

    private static void add(TileEntity machine, int channel, long tick, int amount) {
        Map<Integer, EventWindow> channels = windows.get(machine);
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
