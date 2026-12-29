package com.nstut.machinometry.create;

import com.nstut.machinometry.api.Reading;
import com.nstut.machinometry.create.mixin.PipeSource;
import com.simibubi.create.content.contraptions.fluids.FluidNetwork;
import com.simibubi.create.content.contraptions.fluids.FluidPropagator;
import com.simibubi.create.content.contraptions.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.contraptions.fluids.PipeConnection;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.World;

import java.util.Map;
import java.util.WeakHashMap;

public final class PumpDelivery {
    private static final Map<FluidNetwork, EventWindow> observed = new WeakHashMap<>();
    private PumpDelivery() {}

    // Delivery belongs to the source endpoint, never to an individual pipe.
    // A split upstream of the clamp makes that amount ambiguous. Walk only
    // connected, loaded, two-port segments and cap the work even for loops.
    private static final int MAX_SEGMENTS = 64;

    private static FluidNetwork source(ServerWorld level, BlockPos pos) {
        Direction downstream = null;
        for (int visited = 0; visited < MAX_SEGMENTS; visited++) {
            if (!level.hasChunkAt(pos)) return null;
            FluidTransportBehaviour pipe = FluidPropagator.getPipe(level, pos);
            if (pipe == null || pipe.interfaces == null || pipe.interfaces.size() != 2) return null;
            PipeConnection intake = null;
            for (PipeConnection connection : pipe.interfaces.values()) {
                // An unloaded neighbour can leave a complete flow cached until
                // Create rebuilds the route. Only the first discharge is new
                // here. Further downstream faces point back to visited pipes.
                if (downstream == null && !level.hasChunkAt(pos.relative(connection.side))) return null;
                PipeConnection.Flow flow = pipe.getFlow(connection.side);
                if (flow == null || !flow.complete) return null;
                if (flow.inbound) {
                    if (intake != null || connection.side == downstream) return null;
                    intake = connection;
                } else if (downstream != null && connection.side != downstream) {
                    return null;
                }
            }
            if (intake == null) return null;
            pos = pos.relative(intake.side);
            if (intake.hasNetwork()) {
                if (!level.hasChunkAt(pos)) return null;
                return ((PipeSource) intake).machinometry$sourceNetwork().orElse(null);
            }
            downstream = intake.side.getOpposite();
        }
        return null;
    }

    static boolean accepts(ServerWorld level, TileEntity target) {
        FluidTransportBehaviour pipe = FluidPropagator.getPipe(level, target.getBlockPos());
        return pipe != null && pipe.interfaces != null && pipe.interfaces.size() == 2;
    }

    static Reading pressure(ServerWorld level, TileEntity target) {
        if (!level.hasChunkAt(target.getBlockPos())) return Reading.unavailable();
        FluidTransportBehaviour pipe = FluidPropagator.getPipe(level, target.getBlockPos());
        if (pipe == null || pipe.interfaces == null || pipe.interfaces.size() != 2) return Reading.unavailable();
        // Net outward pressure on the discharge face, after Create divides
        // pump pressure across parallel branches. This is not an RPM proxy.
        float pressure = 0;
        for (PipeConnection face : pipe.interfaces.values()) {
            if (!level.hasChunkAt(target.getBlockPos().relative(face.side))) return Reading.unavailable();
            pressure = Math.max(pressure, face.comparePressure());
        }
        return Reading.of(pressure);
    }

    static Reading rate(ServerWorld level, TileEntity target) {
        FluidNetwork network = source(level, target.getBlockPos());
        if (network == null) return Reading.unavailable();
        long tick = level.getGameTime();
        EventWindow events = observed.get(network);
        if (events == null || events.expired(tick)) {
            events = new EventWindow(tick);
            observed.put(network, events);
        }
        java.math.BigInteger amount = events.read(tick);
        return amount == null ? Reading.warmingUp() : Reading.of(amount);
    }

    public static void reset(World level, FluidNetwork network) {
        if (level instanceof ServerWorld) observed.remove(network);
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
