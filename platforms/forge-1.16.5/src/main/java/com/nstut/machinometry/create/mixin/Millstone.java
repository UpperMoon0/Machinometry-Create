package com.nstut.machinometry.create.mixin;

import com.nstut.machinometry.create.Observations;
import com.simibubi.create.content.contraptions.components.millstone.MillstoneTileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MillstoneTileEntity.class, remap = false)
abstract class Millstone {
    // Only a committed recipe reaches the final return. Earlier returns reject the work.
    @Inject(method = "process", at = @At("TAIL"), require = 1, allow = 1)
    private void machinometry$completedMillstone(CallbackInfo ci) {
        Observations.event((MillstoneTileEntity) (Object) this);
    }
}
