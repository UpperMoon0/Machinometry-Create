package com.nstut.machinometry.create.mixin;

import com.nstut.machinometry.create.Observations;
import com.simibubi.create.content.contraptions.components.mixer.MechanicalMixerTileEntity;
import com.simibubi.create.content.contraptions.processing.BasinOperatingTileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BasinOperatingTileEntity.class, remap = false)
abstract class Mixer {
    // Only a committed recipe reaches the final return. Earlier returns reject the work.
    @Inject(method = "applyBasinRecipe", at = @At("TAIL"), require = 1, allow = 1)
    private void machinometry$completedMixer(CallbackInfo ci) {
        if ((Object) this instanceof MechanicalMixerTileEntity)
            Observations.event((MechanicalMixerTileEntity) (Object) this);
    }
}
