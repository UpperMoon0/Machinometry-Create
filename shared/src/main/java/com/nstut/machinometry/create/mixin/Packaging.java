package com.nstut.machinometry.create.mixin;

import com.nstut.machinometry.create.Observations;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PackagerBlockEntity.class, remap = false)
abstract class Packaging {
    // The queue and direct output branches are mutually exclusive. A queued
    // package later becomes heldBox during tick, outside attemptToSend.
    @Inject(method = "attemptToSend", require = 2, allow = 2, at = {
            @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z", shift = At.Shift.AFTER),
            @At(value = "INVOKE", target = "Lcom/simibubi/create/content/logistics/packager/PackagerBlockEntity;triggerStockCheck()V")
    })
    private void machinometry$packaged(CallbackInfo ci) {
        Observations.event((PackagerBlockEntity) (Object) this);
    }
}
