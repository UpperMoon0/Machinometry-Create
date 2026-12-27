package com.nstut.machinometry.create.mixin;

import com.nstut.machinometry.create.Observations;
import com.simibubi.create.content.contraptions.relays.belt.BeltTileEntity;
import com.simibubi.create.content.contraptions.relays.belt.transport.BeltInventory;
import com.simibubi.create.content.contraptions.relays.belt.transport.TransportedItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.objectweb.asm.Opcodes;

@Mixin(value = BeltInventory.class, remap = false)
abstract class BeltCrossing {
    @Shadow @Final BeltTileEntity belt;

    // Immediately after the actual movement, before the end-of-belt insertion or ejection.
    @Redirect(method = "tick", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/contraptions/relays/belt/transport/TransportedItemStack;getTargetSideOffset()F"))
    private float machinometry$observeMovement(TransportedItemStack item) {
        Observations.cross(belt, item.prevBeltPosition, item.beltPosition, item.stack.getCount());
        return item.getTargetSideOffset();
    }

    // A processing HOLD moves the stack across the same plane in a different
    // branch. The locked stack skips the normal movement above for this tick.
    @Inject(method = "handleBeltProcessingAndCheckIfRemoved", at = @At(value = "FIELD",
            target = "Lcom/simibubi/create/content/contraptions/relays/belt/transport/TransportedItemStack;beltPosition:F",
            opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void machinometry$observeHold(TransportedItemStack item, float next, boolean stopped,
                                           CallbackInfoReturnable<Boolean> cir) {
        Observations.cross(belt, item.prevBeltPosition, item.beltPosition, item.stack.getCount());
    }
}
