package com.nstut.machinometry.create;

import com.melonstudios.createlegacy.block.IGoggleInfo;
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
    private final boolean beltMeter;

    GoggleProbe(Instrument instrument, Provider provider, int interval) {
        super(instrument, provider, interval);
        beltMeter = instrument.id().equals(Dial.MOD + ":" + Dial.BELT_THROUGHPUT_METER.path());
    }

    @Override public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side) {
        if (beltMeter) {
            BlockPos target = pos.offset(side.getOpposite());
            if (!world.isBlockLoaded(target)) return false;
            IBlockState state = world.getBlockState(target);
            // Create Legacy has full-width rails. Dock to one side without occupying the cargo lane.
            if (state.getBlock() instanceof BlockBeltLegacy
                    && (side.getAxis() == EnumFacing.Axis.Y || side.getAxis() == state.getValue(BlockBeltLegacy.AXIS)))
                return false;
        }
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
