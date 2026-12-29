package com.nstut.machinometry.create.mixin;

import com.nstut.machinometry.create.Observations;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MechanicalPressBlockEntity.class, remap = false)
abstract class Press {
    @Inject(method = "onPressingCompleted", at = @At("RETURN"))
    private void machinometry$completed(CallbackInfo ci) {
        Observations.event((MechanicalPressBlockEntity) (Object) this);
    }
}
