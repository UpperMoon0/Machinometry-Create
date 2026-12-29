package com.nstut.machinometry.create;

import com.melonstudios.createlegacy.block.kinetic.BlockRotator;
import com.nstut.machinometry.api.Instrument;
import com.nstut.machinometry.api.Provider;
import java.util.Locale;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** The clamp is derived at render time so the existing six metadata values remain valid. */
final class ShaftMount extends GoggleProbe {
    enum Clamp implements IStringSerializable {
        NONE, X, Y, Z;
        @Override public String getName() { return name().toLowerCase(Locale.ROOT); }
    }

    private static final PropertyEnum<Clamp> CLAMP = PropertyEnum.create("clamp", Clamp.class);

    ShaftMount(Instrument instrument, Provider provider, int interval) {
        super(instrument, provider, interval);
        setDefaultState(getDefaultState().withProperty(CLAMP, Clamp.NONE));
    }

    @Override protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, CLAMP);
    }

    private static EnumFacing.Axis shaft(IBlockAccess level, BlockPos pos) {
        if (level instanceof World && !((World) level).isBlockLoaded(pos)) return null;
        IBlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof BlockRotator && state.getValue(BlockRotator.VARIANT) == BlockRotator.Variant.SHAFT
                ? state.getValue(BlockRotator.AXIS) : null;
    }

    @Override public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side) {
        return shaft(world, pos.offset(side.getOpposite())) != side.getAxis()
                && super.canPlaceBlockOnSide(world, pos, side);
    }

    @Override public IBlockState getActualState(IBlockState state, IBlockAccess level, BlockPos pos) {
        if (OffsetCheck.bound(level.getTileEntity(pos))) return state;
        EnumFacing face = state.getValue(FACING);
        BlockPos target = pos.offset(face.getOpposite());
        EnumFacing.Axis axis = shaft(level, target);
        if (axis == null || axis == face.getAxis()) return state;
        // The first radial attachment in face order owns the shared split bearing.
        for (EnumFacing side : EnumFacing.values()) {
            if (side == face) break;
            if (side.getAxis() == axis) continue;
            BlockPos other = target.offset(side);
            if (level instanceof World && !((World) level).isBlockLoaded(other)) continue;
            IBlockState peer = level.getBlockState(other);
            if (peer.getBlock() instanceof ShaftMount && peer.getValue(FACING) == side && !OffsetCheck.bound(level.getTileEntity(other))) return state;
        }
        return state.withProperty(CLAMP, Clamp.valueOf(axis.name()));
    }
}
