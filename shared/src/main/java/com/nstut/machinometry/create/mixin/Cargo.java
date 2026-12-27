package com.nstut.machinometry.create.mixin;

import com.nstut.machinometry.create.Observations;
import com.simibubi.create.content.contraptions.actors.psi.PortableStorageInterfaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PortableStorageInterfaceBlockEntity.class, remap = false)
abstract class Cargo {
    @Inject(method = "onContentTransferred", at = @At("RETURN"))
    private void machinometry$transferred(CallbackInfo ci) {
        Observations.event((PortableStorageInterfaceBlockEntity) (Object) this);
    }
}
