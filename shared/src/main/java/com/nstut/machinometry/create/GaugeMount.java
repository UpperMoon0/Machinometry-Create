package com.nstut.machinometry.create;

import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.Provider;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.steamEngine.SteamEngineBlock;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltPart;
import com.simibubi.create.content.kinetics.belt.BeltSlope;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * A side-mounted pickup. The native relay stays in the shaft/pipe cell, retaining its
 * connections, network, block entity, fluid transactions and original removal rules.
 */
final class GaugeMount extends ProbeBlock {
    enum Clamp implements StringRepresentable {
        NONE, X, Y, Z;
        @Override public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    static final EnumProperty<Clamp> CLAMP = EnumProperty.create("clamp", Clamp.class);
    private final Gauge gauge;

    static ProbeBlock create(Gauge gauge, Provider provider, int interval) {
        switch (gauge) {
            case BELT_THROUGHPUT_METER:
            case PUMP_FLOW_METER:
            case PUMP_PRESSURE_GAUGE:
            case PRECISION_TACHOMETER:
            case STRESS_LOAD_GAUGE:
            case STRESS_CAPACITY_GAUGE:
            case NETWORK_ACTIVITY_GAUGE:
            case OVERSTRESS_INDICATOR:
            case MACHINE_UPTIME_METER:
                return new GaugeMount(gauge, provider, interval);
            default:
                return new ProbeBlock(gauge.instrument, provider, interval) {
                    @Override public boolean primaryMode() {
                        return gauge != Gauge.FLUID_TANK_GAUGE && super.primaryMode();
                    }

                    public boolean acceptsTarget(ServerLevel server, BlockPos target, Direction face) {
                        return gauge.accepts(server, server.getBlockEntity(target));
                    }

                    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
                        return reserved(context) ? null : super.getStateForPlacement(context);
                    }
                };
        }
    }

    public boolean acceptsTarget(ServerLevel server, BlockPos target, Direction face) {
        return gauge.accepts(server, server.getBlockEntity(target));
    }

    private GaugeMount(Gauge gauge, Provider provider, int interval) {
        super(gauge.instrument, provider, interval);
        this.gauge = gauge;
        registerDefaultState(defaultBlockState().setValue(CLAMP, Clamp.NONE));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CLAMP);
    }

    private Direction.Axis axis(BlockState state) {
        if (gauge == Gauge.BELT_THROUGHPUT_METER) {
            // Only a bare flat middle span has clearance under both edges.
            if (!(state.getBlock() instanceof BeltBlock) || state.getValue(BeltBlock.CASING)
                    || state.getValue(BeltBlock.PART) != BeltPart.MIDDLE
                    || state.getValue(BeltBlock.SLOPE) != BeltSlope.HORIZONTAL) return null;
            return state.getValue(BlockStateProperties.HORIZONTAL_FACING).getAxis();
        }
        if (gauge == Gauge.PUMP_FLOW_METER || gauge == Gauge.PUMP_PRESSURE_GAUGE) return PipeMount.axis(state);
        return ShaftBlock.isShaft(state) ? state.getValue(BlockStateProperties.AXIS) : null;
    }

    private static boolean reserved(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        return reserved(context.getLevel(), context.getClickedPos().relative(side.getOpposite()), side);
    }

    // Protect working faces even for flat panels, which have no collar geometry.
    static boolean reserved(Level level, BlockPos target, Direction side) {
        if (!level.hasChunkAt(target)) return true;
        BlockState state = level.getBlockState(target);
        if (state.getBlock() instanceof IRotate && ((IRotate) state.getBlock()).hasShaftTowards(level, target, state, side))
            return true;
        if (state.getBlock() instanceof BeltBlock)
            return side.getAxis() == Direction.Axis.Y || side.getAxis() == state.getValue(BlockStateProperties.HORIZONTAL_FACING).getAxis();
        if (AllBlocks.MECHANICAL_PUMP.has(state)) return side.getAxis() == state.getValue(BlockStateProperties.FACING).getAxis();
        if (AllBlocks.MECHANICAL_PRESS.has(state) || AllBlocks.MECHANICAL_MIXER.has(state)) return side == Direction.DOWN;
        if (AllBlocks.MILLSTONE.has(state)) return side == Direction.UP;
        if (AllBlocks.PORTABLE_STORAGE_INTERFACE.has(state)) return side == state.getValue(BlockStateProperties.FACING);
        if (AllBlocks.STEAM_ENGINE.has(state)) return side == SteamEngineBlock.getFacing(state);
        if (AllBlocks.FACTORY_GAUGE.has(state)) return side == FactoryPanelBlock.connectedDirection(state);
        if (AllBlocks.PACKAGER.has(state)) return side.getAxis() == state.getValue(BlockStateProperties.FACING).getAxis();
        return PipeMount.axis(state) == side.getAxis();
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        if (reserved(context)) return null;
        BlockState state = super.getStateForPlacement(context);
        BlockPos target = context.getClickedPos().relative(context.getClickedFace().getOpposite());
        return mount(state, axis(context.getLevel().getBlockState(target)), context.getLevel(), target);
    }

    private BlockState mount(BlockState state, Direction.Axis axis, LevelAccessor level, BlockPos target) {
        Direction face = state.getValue(FACING);
        if (axis == null || axis == face.getAxis()
                || (gauge == Gauge.BELT_THROUGHPUT_METER && face.getAxis() == Direction.Axis.Y))
            return state.setValue(CLAMP, Clamp.NONE);
        if (OffsetCheck.bound(level.getBlockEntity(target.relative(face)))) return state.setValue(CLAMP, Clamp.NONE);
        // Multiple instruments can share a pickup, but only one renders the physical collar.
        for (Direction side : Direction.values()) {
            if (side == face || side.getAxis() == axis) continue;
            BlockPos other = target.relative(side);
            if (!level.hasChunkAt(other)) continue;
            BlockState peer = level.getBlockState(other);
            if (peer.getBlock() instanceof GaugeMount && peer.getValue(FACING) == side
                    && peer.getValue(CLAMP).name().equals(axis.name())) return state.setValue(CLAMP, Clamp.NONE);
        }
        return state.setValue(CLAMP, Clamp.valueOf(axis.name()));
    }

    @Override public BlockState updateShape(BlockState state, Direction side, BlockState neighbour,
                                             LevelAccessor level, BlockPos pos, BlockPos other) {
        if (side == state.getValue(FACING).getOpposite()) return mount(state, axis(neighbour), level, other);
        return super.updateShape(state, side, neighbour, level, pos, other);
    }

    @Override public BlockState rotate(BlockState state, Rotation rotation) {
        BlockState turned = super.rotate(state, rotation);
        Clamp axis = state.getValue(CLAMP);
        if ((rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90)
                && (axis == Clamp.X || axis == Clamp.Z)) {
            return turned.setValue(CLAMP, axis == Clamp.X ? Clamp.Z : Clamp.X);
        }
        return turned;
    }

    @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!level.isClientSide && old.getBlock() != this) level.scheduleTick(pos, this, 1);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        super.onRemove(state, level, pos, replacement, moving);
        if (level.isClientSide || replacement.getBlock() == this || state.getValue(CLAMP) == Clamp.NONE) return;
        refitPeers(level, pos, state);
    }

    private void refitPeers(Level level, BlockPos pos, BlockState state) {
        BlockPos target = pos.relative(state.getValue(FACING).getOpposite());
        for (Direction side : Direction.values()) {
            BlockPos other = target.relative(side);
            if (other.equals(pos) || !level.hasChunkAt(other)) continue;
            BlockState peer = level.getBlockState(other);
            if (peer.getBlock() instanceof GaugeMount && peer.getValue(FACING) == side) {
                level.scheduleTick(other, peer.getBlock(), 1);
            }
        }
    }

    @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        refit(state, level, pos);
    }

    // Existing worlds lack the clamp property. This optional hook also works with
    // pre-hook foundation binaries, where placement and neighbour changes still fit it.
    public void onFirstSample(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() == this) refit(state, level, pos);
    }

    private void refit(BlockState state, ServerLevel level, BlockPos pos) {
        BlockPos target = pos.relative(state.getValue(FACING).getOpposite());
        // Unbinding or moving the pickup can release a collar for another panel.
        boolean offset = OffsetCheck.bound(level.getBlockEntity(pos));
        if (!offset && !level.hasChunkAt(target)) return;
        BlockState updated = offset
                ? state.setValue(CLAMP, Clamp.NONE) : mount(state, axis(level.getBlockState(target)), level, target);
        if (updated != state) {
            level.setBlockAndUpdate(pos, updated);
            if (updated.getValue(CLAMP) == Clamp.NONE) refitPeers(level, pos, state);
        }
    }
}
