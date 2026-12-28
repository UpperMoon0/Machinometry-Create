package com.nstut.machinometry.create;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.tileentity.TileEntity;

public final class MillstoneEvents {
    /** Added only when the pinned server-side completion hook was found. */
    public interface Instrumented {}
    private static final Map<TileEntity, MillstoneWindow> windows = new WeakHashMap<>();

    private MillstoneEvents() {}

    public static void completed(Object instance) {
        if (windows.isEmpty()) return;
        MillstoneWindow window = windows.get(instance);
        if (window != null) window.completed(((TileEntity) instance).getWorld().getTotalWorldTime());
    }

    static int sample(TileEntity millstone, long tick) {
        return windows.computeIfAbsent(millstone, key -> new MillstoneWindow()).sample(tick);
    }
}
