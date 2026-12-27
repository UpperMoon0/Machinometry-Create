package com.nstut.machinometry.create;

import com.nstut.machinometry.api.Reading;
import com.nstut.machinometry.create.mixin.PipeSource;
import com.simibubi.create.content.contraptions.fluids.FluidNetwork;
import com.simibubi.create.content.contraptions.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.contraptions.fluids.PumpBlock;
import com.simibubi.create.content.contraptions.fluids.PumpTileEntity;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.World;

import java.util.Map;
import java.util.WeakHashMap;

public final class PumpDelivery {
    private static final Map<FluidNetwork, EventWindow> observed = new WeakHashMap<>();
    private PumpDelivery() {}

    static Reading rate(ServerWorld level, PumpTileEntity pump) {
        if (!pump.getBlockState().hasProperty(PumpBlock.FACING)) return Reading.unavailable();
        net.minecraft.util.Direction front = pump.getBlockState().getValue(PumpBlock.FACING);
        net.minecraft.util.Direction intake = pump.isPullingOnSide(true) ? front : front.getOpposite();
        if (!level.hasChunkAt(pump.getBlockPos().relative(intake))) return Reading.unavailable();
        FluidTransportBehaviour behaviour = pump.getBehaviour(FluidTransportBehaviour.TYPE);
        if (behaviour == null) return Reading.unavailable();
        com.simibubi.create.content.contraptions.fluids.PipeConnection connection = behaviour.getConnection(intake);
        if (connection == null || !connection.hasNetwork()) return Reading.unavailable();
        FluidNetwork network = ((PipeSource) connection).machinometry$sourceNetwork().orElse(null);
        if (network == null) return Reading.unavailable();
        long tick = level.getGameTime();
        EventWindow events = observed.get(network);
        if (events == null || events.expired(tick)) {
            events = new EventWindow(tick);
            observed.put(network, events);
        }
        java.math.BigInteger amount = events.read(tick);
        return amount == null ? Reading.unavailable() : Reading.of(amount);
    }

    public static boolean watching(World level, FluidNetwork network) {
        return level instanceof ServerWorld && observed.containsKey(network);
    }

    public static void delivered(World level, FluidNetwork network, long amount) {
        if (!(level instanceof ServerWorld) || amount <= 0) return;
        EventWindow window = observed.get(network);
        if (window == null) return;
        if (window.expired(level.getGameTime())) observed.remove(network);
        else window.add(level.getGameTime(), amount);
    }
}
