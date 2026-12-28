package com.nstut.machinometry.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.FluidPropagator;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

final class PipeMount {
    private PipeMount() {}

    static Direction.Axis axis(BlockState state) {
        // The split collar fits a bare 8x8 copper tube. A pump, casing or
        // smart pipe has its own housing and uses the flat contact instead.
        return AllBlocks.FLUID_PIPE.has(state) ? FluidPropagator.getStraightPipeAxis(state) : null;
    }
}
