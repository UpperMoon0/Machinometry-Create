package com.nstut.machinometry.create.mixin;

import com.nstut.machinometry.create.PumpDelivery;
import com.simibubi.create.content.fluids.FluidNetwork;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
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
            target = "Lnet/neoforged/neoforge/fluids/capability/IFluidHandler;fill(Lnet/neoforged/neoforge/fluids/FluidStack;"
                    + "Lnet/neoforged/neoforge/fluids/capability/IFluidHandler$FluidAction;)I"))
    private int machinometry$fill(IFluidHandler target, FluidStack offered, IFluidHandler.FluidAction action) {
        int accepted = target.fill(offered, action);
        if (action.execute()) PumpDelivery.delivered(world, (FluidNetwork) (Object) this, accepted);
        return accepted;
    }
}
