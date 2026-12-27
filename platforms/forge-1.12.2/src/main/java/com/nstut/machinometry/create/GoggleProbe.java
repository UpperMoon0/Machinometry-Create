package com.nstut.machinometry.create;

import com.melonstudios.createlegacy.block.IGoggleInfo;
import com.nstut.machinometry.api.Instrument;
import com.nstut.machinometry.api.ProbeBlock;
import com.nstut.machinometry.api.ProbeBlockEntity;
import com.nstut.machinometry.api.Provider;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

final class GoggleProbe extends ProbeBlock implements IGoggleInfo {
    GoggleProbe(Instrument instrument, Provider provider, int interval) {
        super(instrument, provider, interval);
    }

    @Override public NonNullList<String> getGoggleInformation(World world, BlockPos pos, IBlockState state) {
        if (!world.isBlockLoaded(pos)) return IGoggleInfo.EMPTY;
        TileEntity tile = world.getTileEntity(pos);
        return tile instanceof ProbeBlockEntity
                ? NonNullList.from("", ((ProbeBlockEntity) tile).display().getUnformattedText())
                : IGoggleInfo.EMPTY;
    }
}
