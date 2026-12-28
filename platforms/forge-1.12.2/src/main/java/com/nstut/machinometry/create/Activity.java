package com.nstut.machinometry.create;

import com.nstut.machinometry.api.Reading;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;

/** Server thread only. Never retain a graph, world, or reference to the weak key. */
public final class Activity {
    private static final Map<TileEntity, Activity> watched = new WeakHashMap<>();
    private long requested;
    private long observed = Long.MIN_VALUE;
    private int size;

    public static void observe(Object member, Map<?, ?> members) {
        if (!(member instanceof TileEntity)) return;
        TileEntity tile = (TileEntity) member;
        if (!(tile.getWorld() instanceof WorldServer) || watched.isEmpty()) return;
        Activity state = watched.get(tile);
        if (state == null) return;
        long tick = tile.getWorld().getTotalWorldTime();
        if (tick < state.requested || tick - state.requested > 20) {
            watched.remove(tile);
            return;
        }
        state.observed = tick;
        state.size = members.size();
    }

    static Reading sample(TileEntity tile, long tick, boolean rotating) {
        Activity state = watched.computeIfAbsent(tile, key -> new Activity());
        state.requested = tick;
        if (!rotating) return Reading.of(0);
        if (state.observed != tick && state.observed != tick - 1) return Reading.unavailable();
        return Reading.of(state.size);
    }
}
