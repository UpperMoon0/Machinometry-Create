package com.nstut.machinometry.create;

import com.nstut.machinometry.api.Reading;
import com.nstut.machinometry.create.mixin.PipeSource;
import com.simibubi.create.content.fluids.FluidNetwork;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.WeakHashMap;

public final class PumpDelivery {
    private static final Map<FluidNetwork, EventWindow> observed = new WeakHashMap<>();
    private PumpDelivery() {}

    static Reading rate(ServerLevel level, PumpBlockEntity pump) {
        if (!pump.getBlockState().hasProperty(PumpBlock.FACING)) return Reading.unavailable();
        var intake = pump.getBlockState().getValue(PumpBlock.FACING).getOpposite();
        if (!level.hasChunkAt(pump.getBlockPos().relative(intake))) return Reading.unavailable();
        var behaviour = pump.getBehaviour(FluidTransportBehaviour.TYPE);
        if (behaviour == null) return Reading.unavailable();
        var connection = behaviour.getConnection(intake);
        if (connection == null || !connection.hasNetwork()) return Reading.unavailable();
        var network = ((PipeSource) connection).machinometry$sourceNetwork().orElse(null);
        if (network == null) return Reading.unavailable();
        long tick = level.getGameTime();
        EventWindow events = observed.get(network);
        if (events == null || events.expired(tick)) {
            events = new EventWindow(tick);
            observed.put(network, events);
        }
        var amount = events.read(tick);
        return amount == null ? Reading.unavailable() : Reading.of(amount);
    }

    public static boolean watching(Level level, FluidNetwork network) {
        return level instanceof ServerLevel && observed.containsKey(network);
    }

    public static void delivered(Level level, FluidNetwork network, long amount) {
        if (!(level instanceof ServerLevel) || amount <= 0) return;
        var window = observed.get(network);
        if (window == null) return;
        if (window.expired(level.getGameTime())) observed.remove(network);
        else window.add(level.getGameTime(), amount);
    }
}
