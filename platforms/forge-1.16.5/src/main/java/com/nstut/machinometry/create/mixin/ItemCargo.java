package com.nstut.machinometry.create.mixin;

import com.nstut.machinometry.create.Observations;
import com.simibubi.create.content.contraptions.components.actors.PortableItemInterfaceTileEntity;
import com.simibubi.create.content.contraptions.components.actors.PortableStorageInterfaceTileEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PortableStorageInterfaceTileEntity.class, remap = false)
abstract class ItemCargo {
    // In 0.3.2g InterfaceItemHandler calls this once per successful non-simulated operation.
    @Inject(method = "onContentTransferred", at = @At("RETURN"), require = 1, allow = 1)
    private void machinometry$cargo(CallbackInfo ci) {
        if ((Object) this instanceof PortableItemInterfaceTileEntity)
            Observations.event((PortableItemInterfaceTileEntity) (Object) this);
    }
}
