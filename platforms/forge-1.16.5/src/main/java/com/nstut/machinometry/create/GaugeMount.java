package com.nstut.machinometry.create;

import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.Provider;
import com.simibubi.create.content.contraptions.relays.belt.BeltBlock;
import com.simibubi.create.content.contraptions.relays.belt.BeltPart;
import com.simibubi.create.content.contraptions.relays.belt.BeltSlope;
import com.simibubi.create.content.contraptions.relays.elementary.ShaftBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.world.server.ServerWorld;
import java.util.Random;
import net.minecraft.util.IStringSerializable;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.world.World;
import net.minecraft.world.IWorld;
import net.minecraft.block.Block;
import net.minecraft.util.Rotation;
import net.minecraft.block.BlockState;
import net.minecraft.state.StateContainer;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.state.EnumProperty;

/**
 * A side-mounted pickup. The native relay stays in the shaft/pipe cell, retaining its
 * connections, network, block entity, fluid transactions and original removal rules.
 */
final class GaugeMount extends ProbeBlock {
    enum Clamp implements IStringSerializable {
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
                return new ProbeBlock(gauge.instrument, provider, interval);
        }
    }

    private GaugeMount(Gauge gauge, Provider provider, int interval) {
        super(gauge.instrument, provider, interval);
        this.gauge = gauge;
        registerDefaultState(defaultBlockState().setValue(CLAMP, Clamp.NONE));
    }

    @Override protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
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

    @Override public BlockState getStateForPlacement(BlockItemUseContext context) {
        BlockState state = super.getStateForPlacement(context);
        BlockPos target = context.getClickedPos().relative(context.getClickedFace().getOpposite());
        World level = context.getLevel();
        if (!level.hasChunkAt(target)) return null;
        Direction.Axis axis = axis(level.getBlockState(target));
        // Reject end caps. The player can attach to any radial face, including up/down.
        if (axis == context.getClickedFace().getAxis()) return null;
        if (gauge == Gauge.BELT_THROUGHPUT_METER && level.getBlockState(target).getBlock() instanceof BeltBlock
                && context.getClickedFace().getAxis() == Direction.Axis.Y) return null;
        return mount(state, axis, level, target);
    }

    private BlockState mount(BlockState state, Direction.Axis axis, IWorld level, BlockPos target) {
        Direction face = state.getValue(FACING);
        if (axis == null || axis == face.getAxis()
                || (gauge == Gauge.BELT_THROUGHPUT_METER && face.getAxis() == Direction.Axis.Y))
            return state.setValue(CLAMP, Clamp.NONE);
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
                                             IWorld level, BlockPos pos, BlockPos other) {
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

    @Override public void onPlace(BlockState state, World level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!level.isClientSide && old.getBlock() != this) level.getBlockTicks().scheduleTick(pos, this, 1);
    }

    @Override public void onRemove(BlockState state, World level, BlockPos pos, BlockState replacement, boolean moving) {
        super.onRemove(state, level, pos, replacement, moving);
        if (level.isClientSide || replacement.getBlock() == this || state.getValue(CLAMP) == Clamp.NONE) return;
        BlockPos target = pos.relative(state.getValue(FACING).getOpposite());
        for (Direction side : Direction.values()) {
            BlockPos other = target.relative(side);
            if (other.equals(pos) || !level.hasChunkAt(other)) continue;
            BlockState peer = level.getBlockState(other);
            if (peer.getBlock() instanceof GaugeMount && peer.getValue(FACING) == side) {
                level.getBlockTicks().scheduleTick(other, peer.getBlock(), 1);
            }
        }
    }

    @Override public void tick(BlockState state, ServerWorld level, BlockPos pos, Random random) {
        refit(state, level, pos);
    }

    // Existing worlds lack the clamp property. This optional hook also works with
    // pre-hook foundation binaries, where placement and neighbour changes still fit it.
    public void onFirstSample(ServerWorld level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() == this) refit(state, level, pos);
    }

    private void refit(BlockState state, ServerWorld level, BlockPos pos) {
        BlockPos target = pos.relative(state.getValue(FACING).getOpposite());
        if (!level.hasChunkAt(target)) return;
        BlockState updated = mount(state, axis(level.getBlockState(target)), level, target);
        if (updated != state) level.setBlockAndUpdate(pos, updated);
    }
}
