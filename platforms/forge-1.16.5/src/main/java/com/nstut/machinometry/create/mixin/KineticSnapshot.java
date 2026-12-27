package com.nstut.machinometry.create.mixin;

import com.simibubi.create.content.contraptions.base.KineticTileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Create publishes these fields to each member in updateFromNetwork.
 * Its calculateStress/calculateCapacity methods can remove members and load chunks. */
@Mixin(value = KineticTileEntity.class, remap = false)
public interface KineticSnapshot {
    @Accessor("capacity") float machinometry$capacity();
    @Accessor("stress") float machinometry$stress();
}
