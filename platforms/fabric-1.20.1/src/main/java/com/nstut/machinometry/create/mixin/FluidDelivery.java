package com.nstut.machinometry.create.mixin;

import com.nstut.machinometry.create.PumpDelivery;
import com.simibubi.create.content.fluids.FluidNetwork;
import io.github.fabricators_of_create.porting_lib.transfer.callbacks.TransactionCallback;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FluidNetwork.class, remap = false)
abstract class FluidDelivery {
    @Shadow Level world;

    // Create reuses the same source object when rebuilding routes.
    @Inject(method = "reset", at = @At("HEAD"), require = 1)
    private void machinometry$reset(CallbackInfo callback) {
        PumpDelivery.reset(world, (FluidNetwork) (Object) this);
    }

    @Redirect(method = "tick", require = 1, allow = 1, at = @At(value = "INVOKE",
            target = "Lnet/fabricmc/fabric/api/transfer/v1/storage/Storage;insert(Ljava/lang/Object;J"
                    + "Lnet/fabricmc/fabric/api/transfer/v1/transaction/TransactionContext;)J"))
    private long machinometry$insert(Storage<Object> target, Object resource, long amount, TransactionContext tx) {
        long accepted = target.insert(resource, amount, tx);
        var network = (FluidNetwork) (Object) this;
        if (accepted > 0 && PumpDelivery.watching(world, network))
            TransactionCallback.onSuccess(tx, () -> PumpDelivery.delivered(world, network, accepted));
        return accepted;
    }
}
