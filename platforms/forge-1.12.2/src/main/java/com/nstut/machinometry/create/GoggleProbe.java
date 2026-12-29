package com.nstut.machinometry.create;

import com.melonstudios.createapi.kinetic.IKineticTileEntity;
import com.melonstudios.createlegacy.block.IGoggleInfo;
import com.melonstudios.createlegacy.block.kinetic.BlockMillstone;
import com.melonstudios.createlegacy.block.kinetic.BlockPress;
import com.melonstudios.createlegacy.util.EnumKineticConnectionType;
import com.melonstudios.createlegacy.block.kinetic.BlockBeltLegacy;
import com.nstut.machinometry.api.Instrument;
import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import com.nstut.machinometry.api.Provider;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.NonNullList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

class GoggleProbe extends ProbeBlock implements IGoggleInfo {
    GoggleProbe(Instrument instrument, Provider provider, int interval) {
        super(instrument, provider, interval);
    }

    public boolean acceptsTarget(net.minecraft.world.WorldServer server, BlockPos target, EnumFacing side) {
        return server.getTileEntity(target) instanceof IKineticTileEntity;
    }

    @Override public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side) {
        BlockPos target = pos.offset(side.getOpposite());
        if (!world.isBlockLoaded(target)) return false;
        IBlockState state = world.getBlockState(target);
        if (state.getBlock() instanceof BlockPress && side == EnumFacing.DOWN) return false;
        if (state.getBlock() instanceof BlockMillstone && side == EnumFacing.UP) return false;
        if (state.getBlock() instanceof BlockBeltLegacy
                && (side.getAxis() == EnumFacing.Axis.Y || side.getAxis() == state.getValue(BlockBeltLegacy.AXIS)))
            return false;
        TileEntity tile = world.getTileEntity(target);
        if (tile instanceof IKineticTileEntity
                && ((IKineticTileEntity) tile).getConnectionType(side) == EnumKineticConnectionType.SHAFT) return false;
        return super.canPlaceBlockOnSide(world, pos, side);
    }

    @Override public NonNullList<String> getGoggleInformation(World world, BlockPos pos, IBlockState state) {
        if (!world.isBlockLoaded(pos)) return IGoggleInfo.EMPTY;
        TileEntity tile = world.getTileEntity(pos);
        return tile instanceof ProbeBlockEntity
                ? NonNullList.from("", ((ProbeBlockEntity) tile).display().getUnformattedText(),
                        new net.minecraft.util.text.TextComponentTranslation(getTranslationKey() + ".scope").getUnformattedText())
                : IGoggleInfo.EMPTY;
    }
}
